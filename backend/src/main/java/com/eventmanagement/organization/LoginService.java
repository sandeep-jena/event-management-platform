package com.eventmanagement.organization;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class LoginService {
    private final OrganizationRepository repository;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;

    public LoginService(OrganizationRepository repository, PasswordEncoder encoder, JwtEncoder jwtEncoder) {
        this.repository = repository;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
    }

    public LoginResponse login(LoginRequest request) {
        Organization organization = repository.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
            .orElseThrow(InvalidCredentialsException::new);
        if (!encoder.matches(request.password(), organization.getPassword())) throw new InvalidCredentialsException();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuedAt(now).expiresAt(now.plus(24, ChronoUnit.HOURS))
            .subject(organization.getId().toString()).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", OrganizationResponse.from(organization));
    }
}
