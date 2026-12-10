package com.eventmanagement.event;

import com.eventmanagement.SecurityConfig;
import com.eventmanagement.organization.*;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import jakarta.servlet.Filter;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventCreationTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private static final String BODY = """
        {"name":"Tech Fest 2027","category":"Technology","eventDate":"2027-06-01",
         "startTime":"09:00:00","endTime":"17:00:00","mode":"OFFLINE","organizationId":999}
        """;

    @Configuration
    @EnableWebMvc
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    @Import({SecurityConfig.class, EventController.class, EventService.class, PublicEventController.class,
        com.eventmanagement.registrationform.RegistrationFormController.class,
        com.eventmanagement.registrationform.RegistrationFormService.class,
        com.eventmanagement.ApiExceptionHandler.class,
        com.eventmanagement.ticket.TicketController.class,
        com.eventmanagement.ticket.TicketService.class,
        com.eventmanagement.participant.ParticipantDashboardController.class,
        com.eventmanagement.participant.ParticipantDashboardService.class})
    static class Config {
        @Bean com.eventmanagement.participant.ParticipantRegistrationRepository registrations() {
            return mock(com.eventmanagement.participant.ParticipantRegistrationRepository.class);
        }
        @Bean EventRepository events() { return mock(EventRepository.class); }
        @Bean OrganizationRepository organizations() { return mock(OrganizationRepository.class); }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getSystemProperties().put("jwt.secret", "test-only-key-for-event-creation-123456789");
        context.register(Config.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    @AfterEach
    void close() {
        context.close();
        System.clearProperty("jwt.secret");
    }

    @Test
    void anonymousCreationIsRejected() throws Exception {
        mvc.perform(post("/api/events").contentType("application/json").content(BODY))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(context.getBean(EventRepository.class));
    }

    private String token(String subject) {
        var claims = JwtClaimsSet.builder().subject(subject).issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60)).build();
        return context.getBean(JwtEncoder.class).encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @Test void participantEndpointsRequireOwnerAndAuthentication() throws Exception {
        for (String path : java.util.List.of("/api/events/12/participants", "/api/events/12/participants/csv")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", "Bearer " + token("8"))).andExpect(status().isNotFound());
        }
        verifyNoInteractions(context.getBean(com.eventmanagement.participant.ParticipantRegistrationRepository.class));
    }

    @Test
    void ownerPublishesAndUnpublishesWithPublicSlugAccess() throws Exception {
        var event = new Event(null, "Tech Fest", "tech-fest", "Details", "Technology",
            java.time.LocalDate.of(2027, 6, 1), java.time.LocalTime.of(9, 0), java.time.LocalTime.of(17, 0),
            null, null, EventMode.ONLINE, null, null, null, null, null, null, null);
        var page = new com.eventmanagement.landingpage.LandingPage();
        page.update(new com.eventmanagement.landingpage.LandingPageConfiguration("Welcome", "Intro", null,
            "#123456", com.eventmanagement.landingpage.FontChoice.SERIF, java.util.List.of(
                new com.eventmanagement.landingpage.LandingPageConfiguration.Section(
                    com.eventmanagement.landingpage.SectionType.ABOUT, "Hidden", "Private draft", 0, false))));
        event.setLandingPage(page);
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenReturn(event);
        when(events.findBySlugAndPublishedTrue("tech-fest"))
            .thenAnswer(invocation -> event.isPublished() ? Optional.of(event) : Optional.empty());
        mvc.perform(get("/api/public/events/tech-fest/registration-form")).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/events/tech-fest/tickets")).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/events/tech-fest")).andExpect(status().isNotFound());
        mvc.perform(post("/api/events/12/publish").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.published").value(true));
        mvc.perform(get("/api/public/events/tech-fest/registration-form")).andExpect(status().isOk())
            .andExpect(jsonPath("$.fields").isArray());
        mvc.perform(get("/api/public/events/tech-fest/tickets")).andExpect(status().isOk())
            .andExpect(jsonPath("$.categories").isArray());
        mvc.perform(get("/api/public/events/tech-fest")).andExpect(status().isOk())
            .andExpect(jsonPath("$.event.name").value("Tech Fest"))
            .andExpect(jsonPath("$.event.organization").doesNotExist())
            .andExpect(jsonPath("$.landingPage.heading").value("Welcome"))
            .andExpect(jsonPath("$.landingPage.sections").isEmpty());
        mvc.perform(post("/api/events/12/unpublish").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.published").value(false));
        mvc.perform(get("/api/public/events/tech-fest")).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/events/missing")).andExpect(status().isNotFound());
    }

    @Test
    void publishingRequiresOwnerAuthenticationAndEssentialDetails() throws Exception {
        for (String action : java.util.List.of("publish", "unpublish")) {
            mvc.perform(post("/api/events/12/" + action)).andExpect(status().isUnauthorized());
            mvc.perform(post("/api/events/12/" + action).header("Authorization", "Bearer " + token("8")))
                .andExpect(status().isNotFound());
        }
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(new Event()));
        mvc.perform(post("/api/events/12/publish").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isBadRequest());
        verify(events, never()).saveAndFlush(any());
    }

    private static final String TICKETS = """
        {"categories":[{"name":"General","description":"Free entry","capacity":10,"price":0}]}
        """;

    @Test
    void ticketsSaveRetrieveAndRetainIds() throws Exception {
        var event = new Event();
        ReflectionTestUtils.setField(event, "totalCapacity", 10);
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenAnswer(invocation -> {
            ReflectionTestUtils.setField(event.getTickets().getFirst(), "id", 25L);
            return event;
        });
        String path = "/api/events/12/tickets";
        String auth = "Bearer " + token("7");
        mvc.perform(put(path).header("Authorization", auth).contentType("application/json").content(TICKETS))
            .andExpect(status().isOk()).andExpect(jsonPath("$.categories[0].id").value(25))
            .andExpect(jsonPath("$.categories[0].price").value(0));
        var original = event.getTickets().getFirst();
        mvc.perform(put(path).header("Authorization", auth).contentType("application/json")
                .content(TICKETS.replace("\"name\":", "\"id\":25,\"name\":")))
            .andExpect(status().isOk());
        assertSame(original, event.getTickets().getFirst());
        mvc.perform(get(path).header("Authorization", auth)).andExpect(status().isOk())
            .andExpect(jsonPath("$.categories[0].capacity").value(10));
    }

    @Test
    void ticketsRejectInvalidConfigurations() throws Exception {
        var event = new Event();
        ReflectionTestUtils.setField(event, "totalCapacity", 10);
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        for (String body : java.util.List.of(TICKETS.replace("10", "0"), TICKETS.replace("10", "-1"),
                TICKETS.replace("10", "11"), TICKETS.replace("General", " "), TICKETS.replace("\"price\":0", "\"price\":1"),
                "{\"categories\":[{\"name\":\"VIP\",\"capacity\":1},{\"name\":\" vip \",\"capacity\":1}]}")) {
            mvc.perform(put("/api/events/12/tickets").header("Authorization", "Bearer " + token("7"))
                    .contentType("application/json").content(body)).andExpect(status().isBadRequest());
        }
        verify(events, never()).saveAndFlush(any());
    }

    @Test
    void ticketsRequireAuthenticationAndOwnership() throws Exception {
        String path = "/api/events/12/tickets";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(put(path).contentType("application/json").content(TICKETS)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", "Bearer " + token("8"))).andExpect(status().isNotFound());
        mvc.perform(put(path).header("Authorization", "Bearer " + token("8"))
                .contentType("application/json").content(TICKETS)).andExpect(status().isNotFound());
        verify(context.getBean(EventRepository.class), times(2)).findByIdAndOrganizationId(12L, 8L);
        verify(context.getBean(EventRepository.class), never()).saveAndFlush(any());
    }

    private static final String FORM = """
        {"fields":[{"id":"meal","label":"Meal","fieldType":"DROPDOWN","required":true,
        "displayOrder":0,"options":["Vegetarian","Other"]}]}
        """;

    @Test
    void registrationFormSavesRetrievesAndRemovesFields() throws Exception {
        var event = new Event();
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        String path = "/api/events/12/registration-form";
        String auth = "Bearer " + token("7");
        mvc.perform(put(path).header("Authorization", auth).contentType("application/json").content(FORM))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fields[0].id").value("meal"));
        mvc.perform(get(path).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fields[0].options[0]").value("Vegetarian"));
        mvc.perform(put(path).header("Authorization", auth).contentType("application/json").content("{\"fields\":[]}"))
            .andExpect(status().isOk()).andExpect(content().json("{\"fields\":[]}"));
    }

    @Test
    void registrationFormRejectsMalformedConfigurations() throws Exception {
        when(context.getBean(EventRepository.class).findByIdAndOrganizationId(12L, 7L))
            .thenReturn(Optional.of(new Event()));
        String field = "{\"id\":\"x\",\"label\":\"X\",\"fieldType\":\"TEXT\",\"required\":false,\"displayOrder\":0,\"options\":[]}";
        for (String body : java.util.List.of(
                FORM.replace("Meal", " "), FORM.replace("DROPDOWN", "UNKNOWN"),
                FORM.replace("[\"Vegetarian\",\"Other\"]", "[]"),
                FORM.replace("Other", "Vegetarian"), FORM.replace("DROPDOWN", "TEXT"),
                FORM.replace("\"displayOrder\":0", "\"displayOrder\":2"),
                "{\"fields\":[" + field + "," + field + "]}", "{\"fields\":null}")) {
            mvc.perform(put("/api/events/12/registration-form").header("Authorization", "Bearer " + token("7"))
                    .contentType("application/json").content(body)).andExpect(status().isBadRequest());
        }
        verify(context.getBean(EventRepository.class), never()).saveAndFlush(any());
    }

    @Test
    void registrationFormRequiresAuthenticationAndOwner() throws Exception {
        String path = "/api/events/12/registration-form";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(put(path).contentType("application/json").content(FORM)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", "Bearer " + token("8"))).andExpect(status().isNotFound());
        mvc.perform(put(path).header("Authorization", "Bearer " + token("8"))
                .contentType("application/json").content(FORM)).andExpect(status().isNotFound());
        verify(context.getBean(EventRepository.class), times(2)).findByIdAndOrganizationId(12L, 8L);
        verify(context.getBean(EventRepository.class), never()).saveAndFlush(any());
    }

    @Test
    void ownerCanUpdateAndDeleteEvent() throws Exception {
        var event = new Event();
        ReflectionTestUtils.setField(event, "id", 12L);
        ReflectionTestUtils.setField(event, "slug", "original-slug");
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenReturn(event);
        mvc.perform(put("/api/events/12").header("Authorization", "Bearer " + token("7"))
                .contentType("application/json").content(BODY))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Tech Fest 2027"))
            .andExpect(jsonPath("$.slug").value("original-slug"));
        verify(events).saveAndFlush(event);
        mvc.perform(delete("/api/events/12").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(events).delete(event);
    }

    @Test
    void missingOrUnownedEventsCannotBeUpdatedOrDeleted() throws Exception {
        for (long id : new long[] {12L, 999L}) {
            mvc.perform(put("/api/events/" + id).header("Authorization", "Bearer " + token("8"))
                    .contentType("application/json").content(BODY)).andExpect(status().isNotFound());
            mvc.perform(delete("/api/events/" + id).header("Authorization", "Bearer " + token("8")))
                .andExpect(status().isNotFound());
            verify(context.getBean(EventRepository.class), times(2)).findByIdAndOrganizationId(id, 8L);
        }
        verify(context.getBean(EventRepository.class), never()).saveAndFlush(any());
        verify(context.getBean(EventRepository.class), never()).delete(any(Event.class));
    }

    @Test
    void updateRejectsInvalidTimesAndAnonymousWrites() throws Exception {
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(new Event()));
        mvc.perform(put("/api/events/12").header("Authorization", "Bearer " + token("7"))
                .contentType("application/json").content(BODY.replace("17:00:00", "08:00:00")))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/events/12").contentType("application/json").content(BODY))
            .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/events/12")).andExpect(status().isUnauthorized());
        verify(events, never()).saveAndFlush(any());
    }

    @Test
    void anonymousReadsAreRejected() throws Exception {
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events/12")).andExpect(status().isUnauthorized());
        verifyNoInteractions(context.getBean(EventRepository.class));
    }

    @Test
    void listingUsesTokenOrganizationAndReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/events").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isOk()).andExpect(content().json("[]"));
        verify(context.getBean(EventRepository.class)).findAllByOrganizationIdOrderByCreatedAtDesc(7L);
    }

    @Test
    void ownedEventCanBeReadButAnotherOrganizationReceives404() throws Exception {
        var event = mock(Event.class);
        when(event.getId()).thenReturn(12L);
        when(event.getName()).thenReturn("Tech Fest");
        var events = context.getBean(EventRepository.class);
        when(events.findByIdAndOrganizationId(12L, 7L)).thenReturn(Optional.of(event));
        when(events.findAllByOrganizationIdOrderByCreatedAtDesc(7L)).thenReturn(java.util.List.of(event));
        mvc.perform(get("/api/events/12").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(12));
        mvc.perform(get("/api/events").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(12));
        mvc.perform(get("/api/events/12").header("Authorization", "Bearer " + token("8")))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/events/999").header("Authorization", "Bearer " + token("7")))
            .andExpect(status().isNotFound());
        verify(events).findByIdAndOrganizationId(12L, 8L);
        verify(events, never()).findById(anyLong());
    }

    @Test
    void authenticatedCreationUsesTokenOwnerAndUniqueSlug() throws Exception {
        var org = new Organization("Example", "org@example.com", "1234567890", "unused", null, null);
        var organizations = context.getBean(OrganizationRepository.class);
        var events = context.getBean(EventRepository.class);
        when(organizations.findById(7L)).thenReturn(Optional.of(org));
        when(events.existsBySlug("tech-fest-2027")).thenReturn(true);
        when(events.saveAndFlush(any())).thenAnswer(invocation -> {
            Event event = invocation.getArgument(0);
            assertSame(org, event.getOrganization());
            ReflectionTestUtils.setField(event, "id", 12L);
            return event;
        });
        var claims = JwtClaimsSet.builder().subject("7").issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60)).build();
        String token = context.getBean(JwtEncoder.class).encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(post("/api/events").header("Authorization", "Bearer " + token)
                .contentType("application/json").content(BODY))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.slug").value("tech-fest-2027-2"))
            .andExpect(jsonPath("$.organization").doesNotExist());
        verify(organizations).findById(7L);
        verify(organizations, never()).findById(999L);
    }
}
