package com.eventmanagement.participant;

import com.eventmanagement.event.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParticipantDashboardService {
    private final EventRepository events;
    private final ParticipantRegistrationRepository registrations;

    public ParticipantDashboardService(EventRepository events, ParticipantRegistrationRepository registrations) {
        this.events = events;
        this.registrations = registrations;
    }

    private Event ownedEvent(Long id, String subject) {
        Long owner;
        try { owner = Long.valueOf(subject); }
        catch (NumberFormatException exception) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity"); }
        return events.findByIdAndOrganizationId(id, owner)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    @Transactional(readOnly = true)
    public ParticipantDashboard get(Long id, String subject, String search, Long ticketId) {
        var event = ownedEvent(id, subject);
        return dashboard(event, search, ticketId);
    }

    private ParticipantDashboard dashboard(Event event, String search, Long ticketId) {
        var all = registrations.findAllByEventIdOrderByCreatedAtDesc(event.getId());
        var counts = all.stream().filter(item -> item.getTicketCategory() != null)
            .collect(Collectors.groupingBy(item -> item.getTicketCategory().getId(), Collectors.counting()));
        var tickets = new ArrayList<>(event.getTickets().stream().map(ticket -> new ParticipantDashboard.TicketCount(
            ticket.getId(), ticket.toResponse().name(), counts.getOrDefault(ticket.getId(), 0L))).toList());
        long ticketless = all.stream().filter(item -> item.getTicketCategory() == null).count();
        if (ticketless > 0) tickets.add(new ParticipantDashboard.TicketCount(0L, "No ticket category", ticketless));
        String query = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        var participants = all.stream().filter(item -> item.getEmail().toLowerCase(Locale.ROOT).contains(query))
            .filter(item -> ticketId == null || ticketId.equals(item.getTicketCategory() == null ? 0L : item.getTicketCategory().getId()))
            .map(item -> new ParticipantDashboard.Participant(item.getRegistrationId(), item.getEmail(),
                item.getTicketCategory() == null ? null : item.getTicketCategory().getId(),
                item.getTicketCategory() == null ? "No ticket category" : item.getTicketCategory().toResponse().name(), item.getCreatedAt(), item.getAnswers())).toList();
        return new ParticipantDashboard(all.size(), tickets, participants);
    }

    @Transactional(readOnly = true)
    public String csv(Long id, String subject, String search, Long ticketId) {
        var event = ownedEvent(id, subject);
        var data = dashboard(event, search, ticketId);
        var fields = event.getRegistrationFields().stream().map(field -> field.toResponse())
            .sorted(Comparator.comparing(field -> field.displayOrder())).toList();
        var header = new ArrayList<>(List.of("Registration ID", "Email", "Ticket category", "Registered at (UTC)"));
        Set<String> usedHeaders = new HashSet<>(header);
        for (var field : fields) {
            String label = field.label();
            String column = label;
            int suffix = 2;
            while (!usedHeaders.add(column)) {
                column = label + " (" + suffix++ + ")";
            }
            header.add(column);
        }
        var csv = new StringBuilder(row(header));
        for (var participant : data.participants()) {
            var values = new ArrayList<>(List.of(participant.registrationId(), participant.email(),
                participant.ticketCategoryName(), participant.createdAt().toString()));
            fields.forEach(field -> values.add(String.join("; ", participant.answers().getOrDefault(field.id(), List.of()))));
            csv.append(row(values));
        }
        return csv.toString();
    }

    private String row(List<String> values) {
        return values.stream().map(value -> {
            String safe = value;
            if (safe.stripLeading().matches("^[=+@-].*")) safe = "'" + safe;
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }).collect(Collectors.joining(",")) + "\r\n";
    }
}
