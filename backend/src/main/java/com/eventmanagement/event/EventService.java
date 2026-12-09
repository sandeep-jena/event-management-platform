package com.eventmanagement.event;

import com.eventmanagement.organization.OrganizationRepository;
import java.text.Normalizer;
import java.util.Locale;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventService {
    private final EventRepository events;
    private final OrganizationRepository organizations;

    public EventService(EventRepository events, OrganizationRepository organizations) {
        this.events = events;
        this.organizations = organizations;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listEvents(String authenticatedSubject) {
        return events.findAllByOrganizationIdOrderByCreatedAtDesc(organizationId(authenticatedSubject))
            .stream().map(EventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id, String authenticatedSubject) {
        return events.findByIdAndOrganizationId(id, organizationId(authenticatedSubject))
            .map(EventResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    private Long organizationId(String subject) {
        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity");
        }
    }

    @Transactional
    public EventResponse setPublished(Long id, String subject, boolean published) {
        var event = events.findByIdAndOrganizationId(id, organizationId(subject))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (published && (event.getName() == null || event.getName().isBlank()
                || event.getSlug() == null || event.getSlug().isBlank()
                || event.getCategory() == null || event.getCategory().isBlank()
                || event.getEventDate() == null || event.getStartTime() == null || event.getEndTime() == null
                || !event.getEndTime().isAfter(event.getStartTime()) || event.getMode() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Publishing requires name, slug, category, date, mode and valid start/end times");
        }
        event.setPublished(published);
        return EventResponse.from(events.saveAndFlush(event));
    }

    @Transactional(readOnly = true)
    public PublicEventResponse getPublishedEvent(String slug) {
        var event = events.findBySlugAndPublishedTrue(slug)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        var page = event.getLandingPage() == null ? null : event.getLandingPage().toResponse();
        if (page != null) {
            page = new com.eventmanagement.landingpage.LandingPageConfiguration(page.heading(), page.introduction(),
                page.highlights(), page.primaryColor(), page.fontChoice(),
                page.sections().stream().filter(section -> section.visible()).toList());
        }
        return new PublicEventResponse(EventResponse.from(event), page);
    }

    @Transactional(readOnly = true)
    public com.eventmanagement.registrationform.RegistrationFormConfiguration getPublicForm(String slug) {
        var event = events.findBySlugAndPublishedTrue(slug)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        return new com.eventmanagement.registrationform.RegistrationFormConfiguration(event.getRegistrationFields()
            .stream().map(field -> field.toResponse()).toList());
    }

    @Transactional(readOnly = true)
    public com.eventmanagement.ticket.TicketConfiguration getPublicTickets(String slug) {
        var event = events.findBySlugAndPublishedTrue(slug)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        return new com.eventmanagement.ticket.TicketConfiguration(event.getTickets().stream().map(ticket -> ticket.toResponse()).toList());
    }

    @Transactional
    public EventResponse updateEvent(Long id, CreateEventRequest request, String authenticatedSubject) {
        var event = events.findByIdAndOrganizationId(id, organizationId(authenticatedSubject))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (request.registrationStart() != null && request.registrationEnd() != null
                && !request.registrationEnd().isAfter(request.registrationStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration end must be after registration start");
        }
        long allocatedCapacity = event.getTickets().stream().mapToLong(ticket -> ticket.getCapacity()).sum();
        if (request.totalCapacity() != null && allocatedCapacity > request.totalCapacity()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event capacity cannot be below ticket capacity");
        }
        event.updateDetails(request);
        return EventResponse.from(events.saveAndFlush(event));
    }

    @Transactional
    public void deleteEvent(Long id, String authenticatedSubject) {
        var event = events.findByIdAndOrganizationId(id, organizationId(authenticatedSubject))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        events.delete(event);
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request, String authenticatedSubject) {
        Long organizationId;
        try {
            organizationId = Long.valueOf(authenticatedSubject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity");
        }
        var organization = organizations.findById(organizationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Organization no longer exists"));
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (request.registrationStart() != null && request.registrationEnd() != null
                && !request.registrationEnd().isAfter(request.registrationStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration end must be after registration start");
        }
        String base = Normalizer.normalize(request.name(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "event";
        base = base.substring(0, Math.min(base.length(), 100));
        String slug = base;
        int suffix = 2;
        while (events.existsBySlug(slug)) {
            slug = base + "-" + suffix++;
        }
        var event = new Event(organization, request.name().trim(), slug, request.description(), request.category(),
            request.eventDate(), request.startTime(), request.endTime(), request.venue(), request.location(),
            request.mode(), request.organizerName(), request.organizerEmail(), request.organizerPhone(),
            request.bannerUrl(), request.totalCapacity(), request.registrationStart(), request.registrationEnd());
        return EventResponse.from(events.saveAndFlush(event));
    }
}
