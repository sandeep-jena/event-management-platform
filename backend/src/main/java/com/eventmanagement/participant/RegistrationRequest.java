package com.eventmanagement.participant;

import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

public record RegistrationRequest(@NotNull @Positive Long ticketCategoryId,
    @NotBlank @Email @Size(max = 255) String email,
    @NotNull @Size(max = 50) Map<@NotBlank String, @NotNull @Size(max = 100) List<@NotNull @Size(max = 4000) String>> answers) {}
