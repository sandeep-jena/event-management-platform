package com.eventmanagement.event;

import jakarta.validation.constraints.*;
import java.time.*;

public record CreateEventRequest(
    @NotBlank @Size(max = 255) String name,
    @Size(max = 4000) String description,
    @NotBlank @Size(max = 100) String category,
    @NotNull LocalDate eventDate,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime,
    @Size(max = 255) String venue,
    @Size(max = 500) String location,
    @NotNull EventMode mode,
    @Size(max = 255) String organizerName,
    @Email @Size(max = 255) String organizerEmail,
    @Size(max = 25) String organizerPhone,
    @Size(max = 500) String bannerUrl,
    @Positive Integer totalCapacity,
    Instant registrationStart,
    Instant registrationEnd
) {}
