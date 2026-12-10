package com.eventmanagement.participant;

import com.eventmanagement.event.EventRepository;
import com.eventmanagement.registrationform.*;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParticipantRegistrationService {
    private final EventRepository events;
    private final ParticipantRegistrationRepository registrations;
    private final Validator validator;
    private final org.springframework.context.ApplicationEventPublisher publisher;

    public ParticipantRegistrationService(EventRepository events, ParticipantRegistrationRepository registrations, Validator validator,
        org.springframework.context.ApplicationEventPublisher publisher) {
        this.events = events;
        this.registrations = registrations;
        this.validator = validator;
        this.publisher = publisher;
    }

    @Transactional
    public RegistrationConfirmation register(String slug, RegistrationRequest request) {
        var event = events.findBySlugForRegistration(slug)
            .filter(item -> item.isPublished())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        Instant now = Instant.now();
        if (event.isRegistrationClosed() || (event.getRegistrationStart() != null && now.isBefore(event.getRegistrationStart()))
                || (event.getRegistrationEnd() != null && !now.isBefore(event.getRegistrationEnd()))) {
            conflict("Registration is closed or outside its registration window");
        }
        com.eventmanagement.ticket.TicketCategory ticket = null;
        if (event.getTickets().isEmpty()) {
            if (request.ticketCategoryId() != null) invalid("This event has no ticket categories; omit ticketCategoryId");
        } else {
            if (request.ticketCategoryId() == null) invalid("Select a ticket category");
            ticket = event.getTickets().stream().filter(item -> request.ticketCategoryId().equals(item.getId())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ticket category for event"));
        }
        validateAnswers(event.getRegistrationFields().stream().map(RegistrationFormField::toResponse).toList(), request.answers());
        if (registrations.existsByEventIdAndEmail(event.getId(), request.email().strip().toLowerCase(Locale.ROOT))) {
            conflict("This email is already registered for this event");
        }
        if (event.getTotalCapacity() != null && registrations.countByEventId(event.getId()) >= event.getTotalCapacity()) conflict("Event is full");
        if (ticket != null && registrations.countByTicketCategoryId(ticket.getId()) >= ticket.getCapacity()) conflict("Ticket category is full");
        String ticketName = ticket == null ? "No ticket category" : ticket.toResponse().name();
        var registration = registrations.saveAndFlush(new ParticipantRegistration(event, ticket, request));
        publisher.publishEvent(new RegistrationEmail(request.email().strip(), event.getName(), event.getEventDate(),
            event.getStartTime(), event.getEndTime(), event.getVenue(), event.getLocation(), ticketName,
            registration.getRegistrationId()));
        return new RegistrationConfirmation(registration.getRegistrationId(), event.getName(), ticket == null ? null : ticket.getId(), ticketName);
    }

    private record EmailValue(@Email String value) {}

    private void validateAnswers(List<RegistrationFormConfiguration.Field> fields, Map<String, List<String>> answers) {
        Set<String> known = new HashSet<>();
        for (var field : fields) {
            known.add(field.id());
            var values = answers.getOrDefault(field.id(), List.of());
            boolean empty = values.isEmpty() || values.stream().allMatch(String::isBlank);
            if (field.fieldType() == FieldType.PHONE) {
                if (field.required() || values.stream().anyMatch(value -> !value.isEmpty())) {
                    if (values.size() != 1 || !values.getFirst().matches("[0-9]{10}")) {
                        invalid("Phone number must contain exactly 10 digits.");
                    }
                }
            }
            if (field.required() && empty) invalid("Missing required answer: " + field.id());
            if (empty) continue;
            if (field.fieldType() != FieldType.CHECKBOX && values.size() != 1) invalid("Expected one answer: " + field.id());
            if (new HashSet<>(values).size() != values.size()) invalid("Duplicate answers: " + field.id());
            for (String value : values) {
                try {
                    switch (field.fieldType()) {
                        case DROPDOWN, RADIO, CHECKBOX -> { if (!field.options().contains(value)) invalid("Invalid choice: " + field.id()); }
                        case NUMBER -> new BigDecimal(value);
                        case DATE -> LocalDate.parse(value);
                        case EMAIL -> { if (!validator.validate(new EmailValue(value)).isEmpty()) invalid("Invalid email answer: " + field.id()); }
                        case PHONE -> { /* Validated above, including required/optional handling. */ }
                        case TEXT -> { }
                    }
                } catch (NumberFormatException | java.time.format.DateTimeParseException exception) {
                    invalid("Invalid answer type: " + field.id());
                }
            }
        }
        if (!known.containsAll(answers.keySet())) invalid("Answers contain fields not configured for this event");
    }

    private void invalid(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private void conflict(String message) { throw new ResponseStatusException(HttpStatus.CONFLICT, message); }
}
