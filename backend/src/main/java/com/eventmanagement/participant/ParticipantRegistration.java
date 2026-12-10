package com.eventmanagement.participant;

import com.eventmanagement.event.Event;
import com.eventmanagement.ticket.TicketCategory;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "participant_registrations", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"event_id", "email"})})
public class ParticipantRegistration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String registrationId;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_category_id", nullable = false)
    private TicketCategory ticketCategory;
    @Column(nullable = false)
    private String email;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, List<String>> answers;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected ParticipantRegistration() {}

    public ParticipantRegistration(Event event, TicketCategory ticket, RegistrationRequest request) {
        this.event = event;
        ticketCategory = ticket;
        email = request.email().strip().toLowerCase(Locale.ROOT);
        answers = new HashMap<>(request.answers());
        registrationId = UUID.randomUUID().toString();
        createdAt = Instant.now();
    }

    public String getRegistrationId() { return registrationId; }
    public String getEmail() { return email; }
    public TicketCategory getTicketCategory() { return ticketCategory; }
    public Map<String, List<String>> getAnswers() { return answers; }
    public Instant getCreatedAt() { return createdAt; }
}
