package com.eventmanagement.organization;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class OrganizationServiceTest {
    private final OrganizationRepository repository = mock(OrganizationRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final OrganizationService service = new OrganizationService(repository, encoder);

    @Test
    void hashesPasswordAndNormalizesEmail() {
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        RegistrationRequest request = new RegistrationRequest("Example Org", " ORG@Example.com ", "1234567890",
            "secret123", null, null);
        OrganizationResponse response = service.register(request);
        assertEquals("org@example.com", response.email());
        var captured = org.mockito.ArgumentCaptor.forClass(Organization.class);
        verify(repository).saveAndFlush(captured.capture());
        assertEquals("org@example.com", captured.getValue().getEmail());
        assertFalse(response.toString().contains("secret123"));
    }

    @Test
    void rejectsExistingEmail() {
        when(repository.existsByEmail("org@example.com")).thenReturn(true);
        var request = new RegistrationRequest("Example", "ORG@example.com", "1234567890", "secret123", null, null);
        assertThrows(DuplicateEmailException.class, () -> service.register(request));
        verify(repository, never()).saveAndFlush(any());
    }
}
