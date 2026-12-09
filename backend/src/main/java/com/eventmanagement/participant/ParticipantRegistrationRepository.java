package com.eventmanagement.participant;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantRegistrationRepository extends JpaRepository<ParticipantRegistration, Long> {
    long countByEventId(Long eventId);
    long countByTicketCategoryId(Long ticketCategoryId);
    boolean existsByEventIdAndEmail(Long eventId, String email);
}
