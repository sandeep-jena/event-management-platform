package com.eventmanagement.registrationform;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events/{eventId}/registration-form")
public class RegistrationFormController {
    private final RegistrationFormService service;

    public RegistrationFormController(RegistrationFormService service) { this.service = service; }

    @GetMapping
    public RegistrationFormConfiguration get(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(eventId, jwt.getSubject());
    }

    @PutMapping
    public RegistrationFormConfiguration save(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody RegistrationFormConfiguration request) {
        return service.save(eventId, jwt.getSubject(), request);
    }
}
