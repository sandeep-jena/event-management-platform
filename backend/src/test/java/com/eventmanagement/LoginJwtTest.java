package com.eventmanagement;

import com.eventmanagement.organization.*;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class LoginJwtTest {
    @Test
    void loginIssuesTokenAcceptedByConfiguredDecoder() {
        var config = new SecurityConfig();
        var key = UUID.randomUUID().toString();
        var password = UUID.randomUUID().toString();
        var encoder = config.passwordEncoder();
        var org = new Organization("Example", "org@example.com", "1234567890",
            encoder.encode(password), null, null);
        ReflectionTestUtils.setField(org, "id", 3L);
        var repository = mock(OrganizationRepository.class);
        when(repository.findByEmail(org.getEmail())).thenReturn(Optional.of(org));
        var service = new LoginService(repository, encoder, config.jwtEncoder(key));
        var response = service.login(new LoginRequest(org.getEmail(), password));
        assertEquals("3", config.jwtDecoder(key).decode(response.token()).getSubject());
    }
}
