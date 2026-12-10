package com.eventmanagement.participant;

import com.eventmanagement.event.*;
import com.eventmanagement.ticket.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParticipantDashboardTest {
    private final EventRepository events = mock(EventRepository.class);
    private final ParticipantRegistrationRepository registrations = mock(ParticipantRegistrationRepository.class);
    private final ParticipantDashboardService service = new ParticipantDashboardService(events, registrations);

    @Test void countsSearchFilterAndCsv() {
        var event = mock(Event.class);
        when(event.getId()).thenReturn(1L);
        var ticket = new TicketCategory();
        ticket.update(new TicketConfiguration.Category(null, "General, \"Free\"", null, 10, null));
        ReflectionTestUtils.setField(ticket, "id", 2L);
        when(event.getTickets()).thenReturn(List.of(ticket));
        when(event.getRegistrationFields()).thenReturn(List.of());
        when(events.findByIdAndOrganizationId(1L, 7L)).thenReturn(Optional.of(event));
        var participant = new ParticipantRegistration(event, ticket, new RegistrationRequest(2L, "visitor@example.com", Map.of()));
        when(registrations.findAllByEventIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(participant));
        var result = service.get(1L, "7", "VISITOR", 2L);
        assertEquals(1, result.totalRegistrations());
        assertEquals(1, result.ticketCounts().getFirst().count());
        assertEquals(1, result.participants().size());
        assertTrue(service.get(1L, "7", "absent", null).participants().isEmpty());
        assertTrue(service.get(1L, "7", "", 99L).participants().isEmpty());
        String csv = service.csv(1L, "7", "", null);
        assertTrue(csv.startsWith("\"Registration ID\",\"Email\""));
        assertTrue(csv.contains("\"General, \"\"Free\"\"\""));
        when(registrations.findAllByEventIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
        assertEquals(0, service.get(1L, "7", null, null).totalRegistrations());
        assertEquals(1, service.csv(1L, "7", null, null).lines().count());
    }

    @Test void unownedEventCannotBeReadOrExported() {
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.get(1L, "8", null, null)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.csv(1L, "8", null, null)).getStatusCode().value());
        verifyNoInteractions(registrations);
    }

    @Test void ticketlessParticipantsHaveCountsFilterAndCsvLabel() {
        var event = mock(Event.class);
        when(event.getId()).thenReturn(1L);
        when(event.getTickets()).thenReturn(List.of());
        when(event.getRegistrationFields()).thenReturn(List.of());
        when(events.findByIdAndOrganizationId(1L, 7L)).thenReturn(Optional.of(event));
        var participant = new ParticipantRegistration(event, null,
            new RegistrationRequest(null, "visitor@example.com", Map.of()));
        when(registrations.findAllByEventIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(participant));
        var dashboard = service.get(1L, "7", null, 0L);
        assertEquals(1, dashboard.totalRegistrations());
        assertEquals(1, dashboard.ticketCounts().getFirst().count());
        assertEquals("No ticket category", dashboard.participants().getFirst().ticketCategoryName());
        assertTrue(service.get(1L, "7", null, 2L).participants().isEmpty());
        assertTrue(service.csv(1L, "7", null, 0L).contains("\"No ticket category\""));
    }

    @Test void csvUsesUniqueReadableLabelsAndKeepsAnswerMapping() {
        var event = mock(Event.class);
        when(event.getId()).thenReturn(1L);
        when(events.findByIdAndOrganizationId(1L, 7L)).thenReturn(Optional.of(event));
        var ticket = new TicketCategory();
        ticket.update(new TicketConfiguration.Category(null, "General", null, 10, null));
        ReflectionTestUtils.setField(ticket, "id", 2L);
        when(event.getTickets()).thenReturn(List.of(ticket));
        var labels = List.of("Full Name", "Full Name", "Full Name (2)", "Email", "Café, \"choice\"");
        var fields = new ArrayList<com.eventmanagement.registrationform.RegistrationFormField>();
        var answers = new LinkedHashMap<String, List<String>>();
        for (int index = 0; index < labels.size(); index++) {
            String id = UUID.randomUUID().toString();
            fields.add(new com.eventmanagement.registrationform.RegistrationFormField(
                new com.eventmanagement.registrationform.RegistrationFormConfiguration.Field(id, labels.get(index),
                    com.eventmanagement.registrationform.FieldType.TEXT, false, index, List.of())));
            answers.put(id, List.of("Answer " + index));
        }
        when(event.getRegistrationFields()).thenReturn(fields);
        var participant = new ParticipantRegistration(event, ticket,
            new RegistrationRequest(2L, "visitor@example.com", answers));
        when(registrations.findAllByEventIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(participant));
        String csv = service.csv(1L, "7", null, null);
        assertEquals("\"Registration ID\",\"Email\",\"Ticket category\",\"Registered at (UTC)\","
            + "\"Full Name\",\"Full Name (2)\",\"Full Name (2) (2)\",\"Email (2)\",\"Café, \"\"choice\"\"\"",
            csv.lines().findFirst().orElseThrow());
        answers.keySet().forEach(id -> assertFalse(csv.contains(id)));
        assertTrue(csv.contains("\"Answer 0\",\"Answer 1\",\"Answer 2\",\"Answer 3\",\"Answer 4\""));
        assertTrue(csv.contains(participant.getRegistrationId()));
        assertTrue(csv.contains("visitor@example.com"));
        assertTrue(csv.contains(participant.getCreatedAt().toString()));
        assertEquals(csv, new String(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8), java.nio.charset.StandardCharsets.UTF_8));
    }
}
