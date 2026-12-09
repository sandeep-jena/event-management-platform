package com.eventmanagement.landingpage;

import com.eventmanagement.event.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LandingPageServiceTest {
    private final EventRepository events = mock(EventRepository.class);
    private final LandingPageService service = new LandingPageService(events);

    private LandingPageConfiguration configuration(List<LandingPageConfiguration.Section> sections) {
        return new LandingPageConfiguration("Welcome", "Introduction", "Highlights", "#123456",
            FontChoice.SANS_SERIF, sections);
    }

    @Test
    void savesRetrievesReordersAndReplacesSections() {
        Event event = mock(Event.class);
        LandingPage page = new LandingPage();
        when(event.getLandingPage()).thenReturn(page);
        when(events.findByIdAndOrganizationId(1L, 7L)).thenReturn(Optional.of(event));
        var about = new LandingPageConfiguration.Section(SectionType.ABOUT, "About", "Details", 2, true);
        var venue = new LandingPageConfiguration.Section(SectionType.VENUE, "Venue", "Address", 0, false);
        service.save(1L, "7", configuration(List.of(about, venue)));
        assertEquals(List.of(venue, about), service.get(1L, "7").sections());
        var edited = new LandingPageConfiguration.Section(SectionType.ABOUT, "Updated", "New details", 0, true);
        service.save(1L, "7", configuration(List.of(edited)));
        assertEquals(List.of(edited), service.get(1L, "7").sections());
    }

    @Test
    void firstSaveCreatesPage() {
        Event event = mock(Event.class);
        when(events.findByIdAndOrganizationId(1L, 7L)).thenReturn(Optional.of(event));
        doAnswer(invocation -> {
            when(event.getLandingPage()).thenReturn(invocation.getArgument(0));
            return null;
        }).when(event).setLandingPage(any());
        assertEquals("Welcome", service.save(1L, "7", configuration(List.of())).heading());
        verify(events).saveAndFlush(event);
    }

    @Test
    void otherOrganizationCannotReadOrSave() {
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> service.get(1L, "8")).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> service.save(1L, "8", configuration(List.of()))).getStatusCode().value());
        verify(events, times(2)).findByIdAndOrganizationId(1L, 8L);
        verify(events, never()).saveAndFlush(any());
    }
}
