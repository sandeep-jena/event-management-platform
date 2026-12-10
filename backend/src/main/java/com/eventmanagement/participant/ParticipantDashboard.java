package com.eventmanagement.participant;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ParticipantDashboard(long totalRegistrations, List<TicketCount> ticketCounts, List<Participant> participants) {
    public record TicketCount(Long ticketCategoryId, String name, long count) {}
    public record Participant(String registrationId, String email, Long ticketCategoryId, String ticketCategoryName,
                              Instant createdAt, Map<String, List<String>> answers) {}
}
