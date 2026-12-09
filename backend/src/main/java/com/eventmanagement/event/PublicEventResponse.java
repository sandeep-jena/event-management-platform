package com.eventmanagement.event;

import com.eventmanagement.landingpage.LandingPageConfiguration;

public record PublicEventResponse(EventResponse event, LandingPageConfiguration landingPage) {}
