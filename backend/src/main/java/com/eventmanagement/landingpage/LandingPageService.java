package com.eventmanagement.landingpage;

import com.eventmanagement.event.Event;
import com.eventmanagement.event.EventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LandingPageService {
    private final EventRepository events;

    public LandingPageService(EventRepository events) { this.events = events; }

    private Event ownedEvent(Long eventId, String subject) {
        Long organizationId;
        try {
            organizationId = Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity");
        }
        return events.findByIdAndOrganizationId(eventId, organizationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    @Transactional
    public LandingPageConfiguration save(Long eventId, String subject, LandingPageConfiguration request) {
        var event = ownedEvent(eventId, subject);
        if (event.getLandingPage() == null) event.setLandingPage(new LandingPage());
        event.getLandingPage().update(request);
        events.saveAndFlush(event);
        return event.getLandingPage().toResponse();
    }

    @Transactional(readOnly = true)
    public LandingPageConfiguration get(Long eventId, String subject) {
        var page = ownedEvent(eventId, subject).getLandingPage();
        if (page == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Landing page not saved yet");
        return page.toResponse();
    }
}
