package com.eventmanagement.participant;

import java.nio.charset.StandardCharsets;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events/{eventId}/participants")
public class ParticipantDashboardController {
    private final ParticipantDashboardService service;
    public ParticipantDashboardController(ParticipantDashboardService service) { this.service = service; }

    @GetMapping
    public ParticipantDashboard get(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) String search, @RequestParam(required = false) Long ticketCategoryId) {
        return service.get(eventId, jwt.getSubject(), search, ticketCategoryId);
    }

    @GetMapping("/csv")
    public ResponseEntity<byte[]> csv(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) String search, @RequestParam(required = false) Long ticketCategoryId) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=participants-" + eventId + ".csv")
            .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(service.csv(eventId, jwt.getSubject(), search, ticketCategoryId).getBytes(StandardCharsets.UTF_8));
    }
}
