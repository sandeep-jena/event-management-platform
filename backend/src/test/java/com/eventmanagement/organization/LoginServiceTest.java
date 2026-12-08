package com.eventmanagement.organization;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;

class LoginServiceTest {
    private final OrganizationRepository repository = mock(OrganizationRepository.class);
    private final JwtEncoder jwtEncoder = mock(JwtEncoder.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final LoginService service = new LoginService(repository, encoder, jwtEncoder);

    @Test
    void validPasswordReturnsTokenAndOrganization() {
        var organization = new Organization("Example", "org@example.com", "1234567890",
            encoder.encode("secret123"), null, null);
        ReflectionTestUtils.setField(organization, "id", 1L);
        when(repository.findByEmail("org@example.com")).thenReturn(Optional.of(organization));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        var response = service.login(new LoginRequest(" ORG@Example.com ", "secret123"));
        assertEquals("org@example.com", response.organization().email());
        verify(jwtEncoder).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void invalidCredentialsHaveSameError() {
        var request = new LoginRequest("missing@example.com", "wrong");
        String missing = assertThrows(InvalidCredentialsException.class, () -> service.login(request)).getMessage();
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.of(
            new Organization("Example", "missing@example.com", "1234567890", encoder.encode("secret123"), null, null)));
        String wrong = assertThrows(InvalidCredentialsException.class, () -> service.login(request)).getMessage();
        assertEquals(missing, wrong);
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void registrationHashCanBeUsedForLogin() {
        var registration = new OrganizationService(repository, encoder);
        var saved = ArgumentCaptor.forClass(Organization.class);
        when(repository.saveAndFlush(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));
        registration.register(new RegistrationRequest("Example", " ORG@Example.com ", "1234567890",
            "secret123", null, null));
        verify(repository).saveAndFlush(saved.capture());
        var organization = saved.getValue();
        ReflectionTestUtils.setField(organization, "id", 1L);
        assertTrue(encoder.matches("secret123", organization.getPassword()));
        when(repository.findByEmail("org@example.com")).thenReturn(Optional.of(organization));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        assertDoesNotThrow(() -> service.login(new LoginRequest(" ORG@Example.com ", "secret123")));
        verify(repository).findByEmail("org@example.com");
    }
}
