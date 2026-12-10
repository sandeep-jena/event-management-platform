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
}
