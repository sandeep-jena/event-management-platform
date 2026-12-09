package com.eventmanagement.event;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findAllByOrganizationIdOrderByCreatedAtDesc(Long organizationId);

    Optional<Event> findByIdAndOrganizationId(Long eventId, Long organizationId);

    Optional<Event> findBySlugAndOrganizationId(String slug, Long organizationId);

    boolean existsBySlug(String slug);
    Optional<Event> findBySlugAndPublishedTrue(String slug);
}
