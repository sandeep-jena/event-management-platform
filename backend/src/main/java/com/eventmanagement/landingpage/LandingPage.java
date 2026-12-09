package com.eventmanagement.landingpage;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Entity
@Table(name = "landing_pages")
public class LandingPage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String heading;
    @Column(length = 2000)
    private String introduction;
    @Column(length = 4000)
    private String highlights;
    private String primaryColor;
    @Enumerated(EnumType.STRING)
    private FontChoice fontChoice;
    @ElementCollection
    @CollectionTable(name = "landing_page_sections", joinColumns = @JoinColumn(name = "landing_page_id"))
    @OrderBy("displayOrder ASC")
    private List<LandingPageSection> sections = new ArrayList<>();

    public LandingPage() {}

    public void update(LandingPageConfiguration configuration) {
        heading = configuration.heading();
        introduction = configuration.introduction();
        highlights = configuration.highlights();
        primaryColor = configuration.primaryColor();
        fontChoice = configuration.fontChoice();
        sections.clear();
        configuration.sections().stream()
            .sorted(Comparator.comparing(LandingPageConfiguration.Section::displayOrder))
            .map(LandingPageSection::new).forEach(sections::add);
    }

    public LandingPageConfiguration toResponse() {
        return new LandingPageConfiguration(heading, introduction, highlights, primaryColor, fontChoice,
            sections.stream().map(LandingPageSection::toResponse).toList());
    }
}
