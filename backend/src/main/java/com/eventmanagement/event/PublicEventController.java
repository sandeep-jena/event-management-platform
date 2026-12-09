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
}
