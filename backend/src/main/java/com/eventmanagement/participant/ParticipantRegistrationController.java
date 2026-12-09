package com.eventmanagement.participant;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/events/{slug}/registrations")
public class ParticipantRegistrationController {
    private final ParticipantRegistrationService service;
    public ParticipantRegistrationController(ParticipantRegistrationService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationConfirmation register(@PathVariable String slug, @Valid @RequestBody RegistrationRequest request) {
        return service.register(slug, request);
    }
}
