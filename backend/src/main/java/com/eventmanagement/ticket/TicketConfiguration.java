package com.eventmanagement.ticket;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record TicketConfiguration(@NotNull @Size(max = 50) List<@NotNull @Valid Category> categories) {
    public record Category(Long id, @NotBlank @Size(max = 255) String name,
                           @Size(max = 2000) String description, @NotNull @Positive Integer capacity,
                           @DecimalMin("0") @DecimalMax("0") BigDecimal price) {}
}
