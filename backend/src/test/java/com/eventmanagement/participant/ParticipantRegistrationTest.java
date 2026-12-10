package com.eventmanagement.participant;

import com.eventmanagement.event.*;
import com.eventmanagement.ticket.*;
import com.eventmanagement.registrationform.*;
import jakarta.validation.Validation;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParticipantRegistrationTest {
    private final EventRepository events = mock(EventRepository.class);
    private final ParticipantRegistrationRepository registrations = mock(ParticipantRegistrationRepository.class);
    private final jakarta.validation.ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    private final org.springframework.context.ApplicationEventPublisher publisher = mock(org.springframework.context.ApplicationEventPublisher.class);
    private final ParticipantRegistrationService service = new ParticipantRegistrationService(events, registrations, factory.getValidator(), publisher);
    private Event event;
    private final RegistrationRequest request = new RegistrationRequest(2L, "visitor@example.com", Map.of("meal", List.of("Veg")));

    @BeforeEach
    void setup() {
        event = new Event(null, "Example", "example", null, "Tech", null, null, null, null, null,
            EventMode.ONLINE, null, null, null, null, 1, null, null);
        ReflectionTestUtils.setField(event, "id", 1L);
        event.setPublished(true);
        var ticket = new TicketCategory();
        ticket.update(new TicketConfiguration.Category(null, "General", null, 1, null));
        ReflectionTestUtils.setField(ticket, "id", 2L);
        event.getTickets().add(ticket);
        event.getRegistrationFields().add(new RegistrationFormField(new RegistrationFormConfiguration.Field(
            "meal", "Meal", FieldType.DROPDOWN, true, 0, List.of("Veg"))));
        when(events.findBySlugForRegistration("example")).thenReturn(Optional.of(event));
        when(registrations.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach void close() { factory.close(); }

    private void rejected(int status, RegistrationRequest input) {
        assertEquals(status, assertThrows(ResponseStatusException.class, () -> service.register("example", input)).getStatusCode().value());
    }

    @Test void successfulRegistrationUsesLockAndGeneratesPublicId() {
        var result = service.register("example", request);
        assertDoesNotThrow(() -> UUID.fromString(result.registrationId()));
        assertEquals("General", result.ticketCategoryName());
        verify(publisher).publishEvent(org.mockito.ArgumentMatchers.argThat((Object published) ->
            published instanceof RegistrationEmail email && email.registrationId().equals(result.registrationId())));
        var order = inOrder(events, registrations);
        order.verify(events).findBySlugForRegistration("example");
        order.verify(registrations).existsByEventIdAndEmail(1L, request.email());
        order.verify(registrations).countByEventId(1L);
        order.verify(registrations).countByTicketCategoryId(2L);
        order.verify(registrations).saveAndFlush(any());
    }

    @Test void rejectsInvalidAnswersAndTickets() {
        rejected(400, new RegistrationRequest(null, request.email(), request.answers()));
        rejected(400, new RegistrationRequest(99L, request.email(), request.answers()));
        rejected(400, new RegistrationRequest(2L, request.email(), Map.of()));
        rejected(400, new RegistrationRequest(2L, request.email(), Map.of("meal", List.of("Other"))));
        rejected(400, new RegistrationRequest(2L, request.email(), Map.of("unknown", List.of("x"))));
        assertFalse(factory.getValidator().validate(new RegistrationRequest(2L, "invalid", Map.of())).isEmpty());
    }

    @Test void ticketlessRegistrationPreservesCapacityDuplicateAndEmailBehavior() {
        event.getTickets().clear();
        var ticketless = new RegistrationRequest(null, request.email(), request.answers());
        assertTrue(factory.getValidator().validate(ticketless).isEmpty());
        var confirmation = service.register("example", ticketless);
        assertNull(confirmation.ticketCategoryId());
        assertEquals("No ticket category", confirmation.ticketCategoryName());
        verify(registrations, never()).countByTicketCategoryId(any());
        var captured = org.mockito.ArgumentCaptor.forClass(ParticipantRegistration.class);
        verify(registrations).saveAndFlush(captured.capture());
        assertNull(captured.getValue().getTicketCategory());
        verify(publisher).publishEvent(org.mockito.ArgumentMatchers.argThat((Object published) ->
            published instanceof RegistrationEmail email && email.ticketName().equals("No ticket category")));
        rejected(400, request);
        when(registrations.countByEventId(1L)).thenReturn(1L);
        rejected(409, ticketless);
        when(registrations.existsByEventIdAndEmail(1L, request.email())).thenReturn(true);
        rejected(409, ticketless);
    }

    @Test void rejectsUnpublishedAndOutsideWindow() {
        event.setPublished(false); rejected(404, request);
        event.setPublished(true);
        ReflectionTestUtils.setField(event, "registrationStart", Instant.now().plusSeconds(3600)); rejected(409, request);
        ReflectionTestUtils.setField(event, "registrationStart", null);
        ReflectionTestUtils.setField(event, "registrationEnd", Instant.now().minusSeconds(1)); rejected(409, request);
    }

    @Test void rejectsFullEventFullCategoryAndDuplicate() {
        when(registrations.countByEventId(1L)).thenReturn(1L); rejected(409, request);
        when(registrations.countByEventId(1L)).thenReturn(0L);
        when(registrations.countByTicketCategoryId(2L)).thenReturn(1L); rejected(409, request);
        when(registrations.existsByEventIdAndEmail(1L, request.email())).thenReturn(true); rejected(409, request);
        verify(registrations, never()).saveAndFlush(any());
        verifyNoInteractions(publisher);
    }

    @Test void secondRequestRecountsAndCannotTakeLastSeatAgain() {
        when(registrations.countByEventId(1L)).thenReturn(0L, 1L);
        service.register("example", request);
        rejected(409, new RegistrationRequest(2L, "second@example.com", request.answers()));
        verify(registrations, times(1)).saveAndFlush(any());
    }

    @Test void mobilePhoneTypeRequiresExactlyTenAsciiDigitsAndPreservesUuid() {
        String id = UUID.randomUUID().toString();
        event.getRegistrationFields().add(new RegistrationFormField(new RegistrationFormConfiguration.Field(
            id, "Mobile", FieldType.PHONE, true, 1, List.of())));
        for (String value : List.of("98765abc10", "987654321", "98765432100", "+9876543210", "９８７６５４３２１０")) {
            var invalid = new RegistrationRequest(2L, request.email(), Map.of("meal", List.of("Veg"), id, List.of(value)));
            var exception = assertThrows(ResponseStatusException.class, () -> service.register("example", invalid));
            assertEquals(400, exception.getStatusCode().value());
            assertEquals("Phone number must contain exactly 10 digits.", exception.getReason());
        }
        verify(registrations, never()).saveAndFlush(any());
        assertDoesNotThrow(() -> service.register("example", new RegistrationRequest(2L, request.email(),
            Map.of("meal", List.of("Veg"), id, List.of("0123456789")))));
    }

    @Test void optionalPhoneAllowsMissingOrEmptyButRejectsInvalidNonemptyValues() {
        String id = UUID.randomUUID().toString();
        event.getRegistrationFields().add(new RegistrationFormField(new RegistrationFormConfiguration.Field(
            id, "Contact Number", FieldType.PHONE, false, 1, List.of())));
        assertDoesNotThrow(() -> service.register("example", request));
        for (var values : List.of(List.<String>of(), List.of(""), List.of("9876543210"))) {
            assertDoesNotThrow(() -> service.register("example", new RegistrationRequest(2L, request.email(),
                Map.of("meal", List.of("Veg"), id, values))));
        }
        for (String value : List.of("123", "12345678901", "abcdefghij", "123-456789", " ")) {
            rejected(400, new RegistrationRequest(2L, request.email(), Map.of("meal", List.of("Veg"), id, List.of(value))));
        }
    }

    @Test void requiredPhoneRejectsEmptyAndTextNamedPhoneNumberKeepsTextValidation() {
        String id = UUID.randomUUID().toString();
        event.getRegistrationFields().add(new RegistrationFormField(new RegistrationFormConfiguration.Field(
            id, "Mobile", FieldType.PHONE, true, 1, List.of())));
        rejected(400, request);
        rejected(400, new RegistrationRequest(2L, request.email(), Map.of("meal", List.of("Veg"), id, List.of(""))));
        event.getRegistrationFields().removeLast();
        event.getRegistrationFields().add(new RegistrationFormField(new RegistrationFormConfiguration.Field(
            id, "Phone Number", FieldType.TEXT, true, 1, List.of())));
        assertDoesNotThrow(() -> service.register("example", new RegistrationRequest(2L, request.email(),
            Map.of("meal", List.of("Veg"), id, List.of("Unrestricted text")))));
    }
}
