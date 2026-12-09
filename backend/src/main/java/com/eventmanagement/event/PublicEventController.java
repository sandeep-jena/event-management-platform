package com.eventmanagement.event;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/events")
public class PublicEventController {
    private final EventService service;

    public PublicEventController(EventService service) { this.service = service; }

    @GetMapping("/{slug}")
    public PublicEventResponse get(@PathVariable String slug) {
        return service.getPublishedEvent(slug);
    }

    @GetMapping("/{slug}/registration-form")
    public com.eventmanagement.registrationform.RegistrationFormConfiguration form(@PathVariable String slug) {
        return service.getPublicForm(slug);
    }

    @GetMapping("/{slug}/tickets")
    public com.eventmanagement.ticket.TicketConfiguration tickets(@PathVariable String slug) {
        return service.getPublicTickets(slug);
    }
}
