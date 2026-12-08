package com.eventmanagement.organization;

import jakarta.validation.constraints.*;

public record RegistrationRequest(
    @NotBlank @Size(max = 255) String name,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Pattern(regexp = "[+0-9() .-]{7,25}") String phone,
    @NotBlank @Size(min = 8, max = 72) String password,
    @Size(max = 255) String logoUrl,
    @Size(max = 2000) String description
) {}
