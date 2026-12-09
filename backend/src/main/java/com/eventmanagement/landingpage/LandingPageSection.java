package com.eventmanagement.landingpage;

import jakarta.persistence.*;

@Embeddable
public class LandingPageSection {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SectionType type;
    @Column(nullable = false)
    private String heading;
    @Column(length = 10000)
    private String content;
    @Column(nullable = false)
    private int displayOrder;
    @Column(nullable = false)
    private boolean visible;

    protected LandingPageSection() {}

    public LandingPageSection(LandingPageConfiguration.Section section) {
        type = section.type();
        heading = section.heading();
        content = section.content();
        displayOrder = section.displayOrder();
        visible = section.visible();
    }

    public LandingPageConfiguration.Section toResponse() {
        return new LandingPageConfiguration.Section(type, heading, content, displayOrder, visible);
    }
}
