package com.eventmanagement.organization;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
    private final OrganizationService service;
    private final LoginService loginService;

    public OrganizationController(OrganizationService service, LoginService loginService) {
        this.service = service;
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.login(request);
    }

    @PostMapping("/register")
    public ResponseEntity<OrganizationResponse> register(@Valid @RequestBody RegistrationRequest request) {
        OrganizationResponse response = service.register(request);
        return ResponseEntity.created(URI.create("/api/organizations/" + response.id())).body(response);
    }
}
