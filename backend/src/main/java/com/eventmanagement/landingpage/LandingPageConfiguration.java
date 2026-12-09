package com.eventmanagement.landingpage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record LandingPageConfiguration(
    @NotBlank @Size(max = 255) String heading,
    @Size(max = 2000) String introduction,
    @Size(max = 4000) String highlights,
    @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}") String primaryColor,
    @NotNull FontChoice fontChoice,
    @NotNull @Size(max = 50) List<@NotNull @Valid Section> sections
) {
    public record Section(@NotNull SectionType type, @NotBlank @Size(max = 255) String heading,
                          @Size(max = 10000) String content, @NotNull @Min(0) Integer displayOrder,
                          @NotNull Boolean visible) {}
}
