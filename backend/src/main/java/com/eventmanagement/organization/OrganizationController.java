package com.eventmanagement.organization;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
    private final OrganizationService service;

    public OrganizationController(OrganizationService service) { this.service = service; }

    @PostMapping("/register")
    public ResponseEntity<OrganizationResponse> register(@Valid @RequestBody RegistrationRequest request) {
        OrganizationResponse response = service.register(request);
        return ResponseEntity.created(URI.create("/api/organizations/" + response.id())).body(response);
    }
}
