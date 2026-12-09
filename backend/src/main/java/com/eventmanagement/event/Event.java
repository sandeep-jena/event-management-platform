package com.eventmanagement.event;

import com.eventmanagement.organization.Organization;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "events", uniqueConstraints = @UniqueConstraint(columnNames = "slug"))
public class Event {
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "event_id", nullable = false)
    @OrderBy("id ASC")
    private java.util.List<com.eventmanagement.ticket.TicketCategory> tickets = new java.util.ArrayList<>();

    public java.util.List<com.eventmanagement.ticket.TicketCategory> getTickets() { return tickets; }
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "event_id", nullable = false)
    @OrderBy("displayOrder ASC")
    private java.util.List<com.eventmanagement.registrationform.RegistrationFormField> registrationFields = new java.util.ArrayList<>();

    public java.util.List<com.eventmanagement.registrationform.RegistrationFormField> getRegistrationFields() {
        return registrationFields;
    }
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "landing_page_id", unique = true)
    private com.eventmanagement.landingpage.LandingPage landingPage;

    public com.eventmanagement.landingpage.LandingPage getLandingPage() { return landingPage; }
    public void setLandingPage(com.eventmanagement.landingpage.LandingPage landingPage) {
        this.landingPage = landingPage;
    }
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, unique = true)
    private String slug;

    @Size(max = 4000)
    @Column(length = 4000)
    private String description;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false)
    private String category;

    @NotNull
    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @NotNull
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @NotNull
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Size(max = 255)
    private String venue;

    @Size(max = 500)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventMode mode;

    @Size(max = 255)
    private String organizerName;

    @Email
    @Size(max = 255)
    private String organizerEmail;

    @Size(max = 25)
    private String organizerPhone;

    @Size(max = 500)
    private String bannerUrl;

    @Positive
    private Integer totalCapacity;

    @Column(nullable = false)
    private boolean published;

    @Column(nullable = false)
    private boolean registrationClosed;

    private Instant registrationStart;
    private Instant registrationEnd;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Event() {}

    public Event(Organization organization, String name, String slug, String description, String category,
                 LocalDate eventDate, LocalTime startTime, LocalTime endTime, String venue, String location,
                 EventMode mode, String organizerName, String organizerEmail, String organizerPhone,
                 String bannerUrl, Integer totalCapacity, Instant registrationStart, Instant registrationEnd) {
        this.organization = organization;
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.category = category;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.location = location;
        this.mode = mode;
        this.organizerName = organizerName;
        this.organizerEmail = organizerEmail;
        this.organizerPhone = organizerPhone;
        this.bannerUrl = bannerUrl;
        this.totalCapacity = totalCapacity;
        this.registrationStart = registrationStart;
        this.registrationEnd = registrationEnd;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void updateDetails(CreateEventRequest request) {
        name = request.name().trim();
        description = request.description();
        category = request.category();
        eventDate = request.eventDate();
        startTime = request.startTime();
        endTime = request.endTime();
        venue = request.venue();
        location = request.location();
        mode = request.mode();
        organizerName = request.organizerName();
        organizerEmail = request.organizerEmail();
        organizerPhone = request.organizerPhone();
        bannerUrl = request.bannerUrl();
        totalCapacity = request.totalCapacity();
        registrationStart = request.registrationStart();
        registrationEnd = request.registrationEnd();
    }

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public LocalDate getEventDate() { return eventDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getVenue() { return venue; }
    public String getLocation() { return location; }
    public EventMode getMode() { return mode; }
    public String getOrganizerName() { return organizerName; }
    public String getOrganizerEmail() { return organizerEmail; }
    public String getOrganizerPhone() { return organizerPhone; }
    public String getBannerUrl() { return bannerUrl; }
    public Integer getTotalCapacity() { return totalCapacity; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public boolean isRegistrationClosed() { return registrationClosed; }
    public Instant getRegistrationStart() { return registrationStart; }
    public Instant getRegistrationEnd() { return registrationEnd; }
    public Instant getCreatedAt() { return createdAt; }
}
