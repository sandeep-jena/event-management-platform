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
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Event e where e.slug = :slug")
    Optional<Event> findBySlugForRegistration(@org.springframework.data.repository.query.Param("slug") String slug);
}
