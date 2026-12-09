package com.eventmanagement.event;

import java.time.*;

public record EventResponse(
    Long id, String name, String slug, String description, String category,
    LocalDate eventDate, LocalTime startTime, LocalTime endTime, String venue, String location,
    EventMode mode, String organizerName, String organizerEmail, String organizerPhone,
    String bannerUrl, Integer totalCapacity, Instant registrationStart, Instant registrationEnd,
    boolean published, boolean registrationClosed, Instant createdAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getName(), event.getSlug(), event.getDescription(),
            event.getCategory(), event.getEventDate(), event.getStartTime(), event.getEndTime(),
            event.getVenue(), event.getLocation(), event.getMode(), event.getOrganizerName(),
            event.getOrganizerEmail(), event.getOrganizerPhone(), event.getBannerUrl(), event.getTotalCapacity(),
            event.getRegistrationStart(), event.getRegistrationEnd(), event.isPublished(),
            event.isRegistrationClosed(), event.getCreatedAt());
    }
}
