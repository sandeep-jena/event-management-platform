package com.eventmanagement.ticket;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events/{eventId}/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) { this.service = service; }

    @GetMapping
    public TicketConfiguration get(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(eventId, jwt.getSubject());
    }

    @PutMapping
    public TicketConfiguration save(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt,
                                     @Valid @RequestBody TicketConfiguration request) {
        return service.save(eventId, jwt.getSubject(), request);
    }
}
