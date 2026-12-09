package com.eventmanagement.participant;

import com.eventmanagement.SecurityConfig;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicRegistrationSecurityTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    @Configuration @EnableWebMvc @EnableWebSecurity
    @Import({SecurityConfig.class, ParticipantRegistrationController.class, com.eventmanagement.ApiExceptionHandler.class})
    static class Config {
        @Bean ParticipantRegistrationService service() { return mock(ParticipantRegistrationService.class); }
    }
    @BeforeEach void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource(
            "test", java.util.Map.of("jwt.secret", java.util.UUID.randomUUID().toString())));
        context.register(Config.class); context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }
    @AfterEach void close() { context.close(); }
    private static final String PAYLOAD = """
        {"ticketCategoryId":1,"email":"participant1@example.com","answers":{
        "meal":"Vegetarian","college":"ABC Engineering College",
        "9ef74e46-6cea-4196-b7de-6a7c4575e3df":"9876543210"}}
        """;

    @Test void scalarAnswersFailBindingBeforeService() throws Exception {
        for (String body : java.util.List.of(PAYLOAD, PAYLOAD.replace("\"meal\":\"Vegetarian\"", "\"meal\":[\"Vegetarian\"]"))) {
            mvc.perform(post("/api/public/events/tech-innovation-summit-2027/registrations")
                    .contentType("application/json").content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("array of strings")))
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertInstanceOf(
                    org.springframework.http.converter.HttpMessageNotReadableException.class, result.getResolvedException()));
        }
        verifyNoInteractions(context.getBean(ParticipantRegistrationService.class));
    }

    @Test void arraysBindCorrectlyAndServiceErrorsHaveSafeMessages() throws Exception {
        var service = context.getBean(ParticipantRegistrationService.class);
        String body = PAYLOAD.replace("\"Vegetarian\"", "[\"Vegetarian\"]")
            .replace("\"ABC Engineering College\"", "[\"ABC Engineering College\"]")
            .replace("\"9876543210\"", "[\"9876543210\"]");
        when(service.register(anyString(), any())).thenReturn(new RegistrationConfirmation("test-id", "Event", 1L, "General"));
        mvc.perform(post("/api/public/events/tech-innovation-summit-2027/registrations")
                .contentType("application/json").content(body)).andExpect(status().isCreated());
        var captured = org.mockito.ArgumentCaptor.forClass(RegistrationRequest.class);
        verify(service).register(anyString(), captured.capture());
        org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of("9876543210"),
            captured.getValue().answers().get("9ef74e46-6cea-4196-b7de-6a7c4575e3df"));
        when(service.register(anyString(), any())).thenThrow(new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid choice: meal"));
        mvc.perform(post("/api/public/events/tech-innovation-summit-2027/registrations")
                .contentType("application/json").content(body)).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Invalid choice: meal"));
    }
    @Test void publicPostReachesControllerAndProtectedPostIsRejected() throws Exception {
        var service = context.getBean(ParticipantRegistrationService.class);
        when(service.register(anyString(), any())).thenReturn(new RegistrationConfirmation("test-id", "Event", 1L, "General"));
        mvc.perform(post("/api/public/events/tech-innovation-summit-2027/registrations")
                .contentType("application/json").content("{\"ticketCategoryId\":1,\"email\":\"test@example.com\",\"answers\":{}}"))
            .andExpect(status().isCreated());
        verify(service).register(eq("tech-innovation-summit-2027"), any());
        mvc.perform(post("/api/events")).andExpect(status().isUnauthorized());
    }
    @Test void errorRedispatchMustNotBeReplacedByAuthenticationChallenge() throws Exception {
        mvc.perform(post("/error").with(request -> {
            request.setDispatcherType(DispatcherType.ERROR);
            request.setAttribute("jakarta.servlet.error.status_code", 400);
            return request;
        })).andExpect(result -> org.junit.jupiter.api.Assertions.assertNotEquals(401, result.getResponse().getStatus()));
    }
}
