package com.eventmanagement.landingpage;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events/{eventId}/landing-page")
public class LandingPageController {
    private final LandingPageService service;

    public LandingPageController(LandingPageService service) { this.service = service; }

    @GetMapping
    public LandingPageConfiguration get(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(eventId, jwt.getSubject());
    }

    @PutMapping
    public LandingPageConfiguration save(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt,
                                          @Valid @RequestBody LandingPageConfiguration request) {
        return service.save(eventId, jwt.getSubject(), request);
    }
}
