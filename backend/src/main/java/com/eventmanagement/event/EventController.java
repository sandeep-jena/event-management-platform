package com.eventmanagement.event;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService service;

    public EventController(EventService service) { this.service = service; }

    @GetMapping
    public List<EventResponse> listEvents(@AuthenticationPrincipal Jwt jwt) {
        return service.listEvents(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public EventResponse getEvent(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.getEvent(id, jwt.getSubject());
    }

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody CreateEventRequest request,
                                                    @AuthenticationPrincipal Jwt jwt) {
        var response = service.createEvent(request, jwt.getSubject());
        return ResponseEntity.created(URI.create("/api/events/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public EventResponse updateEvent(@PathVariable Long id, @Valid @RequestBody CreateEventRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.updateEvent(id, request, jwt.getSubject());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.deleteEvent(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publish")
    public EventResponse publish(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.setPublished(id, jwt.getSubject(), true);
    }

    @PostMapping("/{id}/unpublish")
    public EventResponse unpublish(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.setPublished(id, jwt.getSubject(), false);
    }
}
