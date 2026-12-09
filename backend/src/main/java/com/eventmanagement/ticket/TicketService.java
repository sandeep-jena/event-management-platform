package com.eventmanagement.ticket;

import com.eventmanagement.event.Event;
import com.eventmanagement.event.EventRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {
    private final EventRepository events;

    public TicketService(EventRepository events) { this.events = events; }

    private Event ownedEvent(Long eventId, String subject) {
        Long owner;
        try {
            owner = Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity");
        }
        return events.findByIdAndOrganizationId(eventId, owner)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    @Transactional(readOnly = true)
    public TicketConfiguration get(Long eventId, String subject) {
        return response(ownedEvent(eventId, subject));
    }

    @Transactional
    public TicketConfiguration save(Long eventId, String subject, TicketConfiguration request) {
        var event = ownedEvent(eventId, subject);
        Set<String> names = new HashSet<>();
        Set<Long> ids = new HashSet<>();
        long total = 0;
        var replacements = new ArrayList<TicketCategory>();
        for (var category : request.categories()) {
            if (!names.add(category.name().strip().toLowerCase(Locale.ROOT))) invalid("Category names must be unique");
            total += category.capacity();
            TicketCategory ticket;
            if (category.id() == null) {
                ticket = new TicketCategory();
            } else {
                if (!ids.add(category.id())) invalid("Category IDs must be unique");
                ticket = event.getTickets().stream().filter(item -> category.id().equals(item.getId())).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category ID does not belong to event"));
            }
            replacements.add(ticket);
        }
        if (event.getTotalCapacity() != null && total > event.getTotalCapacity()) invalid("Ticket capacities exceed event capacity");
        for (int i = 0; i < replacements.size(); i++) replacements.get(i).update(request.categories().get(i));
        event.getTickets().removeIf(ticket -> !replacements.contains(ticket));
        for (var ticket : replacements) if (!event.getTickets().contains(ticket)) event.getTickets().add(ticket);
        events.saveAndFlush(event);
        return response(event);
    }

    private TicketConfiguration response(Event event) {
        return new TicketConfiguration(event.getTickets().stream().map(TicketCategory::toResponse).toList());
    }

    private void invalid(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
