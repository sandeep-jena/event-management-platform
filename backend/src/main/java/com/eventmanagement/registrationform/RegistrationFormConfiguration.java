package com.eventmanagement.registrationform;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record RegistrationFormConfiguration(
    @NotNull @Size(max = 50) List<@NotNull @Valid Field> fields
) {
    public record Field(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{1,64}") String id,
        @NotBlank @Size(max = 255) String label,
        @NotNull FieldType fieldType,
        @NotNull Boolean required,
        @NotNull @Min(0) Integer displayOrder,
        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 255) String> options
    ) {}
}
