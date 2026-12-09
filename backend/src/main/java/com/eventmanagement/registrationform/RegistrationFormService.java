package com.eventmanagement.registrationform;

import com.eventmanagement.event.Event;
import com.eventmanagement.event.EventRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationFormService {
    private final EventRepository events;

    public RegistrationFormService(EventRepository events) { this.events = events; }

    private Event ownedEvent(Long eventId, String subject) {
        Long owner;
        try {
            owner = Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid organization identity");
        }
        return events.findByIdAndOrganizationId(eventId, owner)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    @Transactional(readOnly = true)
    public RegistrationFormConfiguration get(Long eventId, String subject) {
        return response(ownedEvent(eventId, subject));
    }

    @Transactional
    public RegistrationFormConfiguration save(Long eventId, String subject, RegistrationFormConfiguration request) {
        var event = ownedEvent(eventId, subject);
        Set<String> ids = new HashSet<>();
        Set<Integer> orders = new HashSet<>();
        for (var field : request.fields()) {
            if (!ids.add(field.id())) invalid("Field IDs must be unique");
            if (!orders.add(field.displayOrder()) || field.displayOrder() >= request.fields().size()) {
                invalid("Display orders must be unique and consecutive starting at zero");
            }
            boolean choice = field.fieldType() == FieldType.DROPDOWN || field.fieldType() == FieldType.RADIO
                || field.fieldType() == FieldType.CHECKBOX;
            if (choice && field.options().isEmpty()) invalid("Choice fields require options");
            if (!choice && !field.options().isEmpty()) invalid("Only choice fields may have options");
            Set<String> options = new HashSet<>();
            for (String option : field.options()) {
                if (!options.add(option.strip().toLowerCase(Locale.ROOT))) invalid("Options must be unique");
            }
        }
        event.getRegistrationFields().clear();
        request.fields().stream().sorted(Comparator.comparing(RegistrationFormConfiguration.Field::displayOrder))
            .map(RegistrationFormField::new).forEach(event.getRegistrationFields()::add);
        events.saveAndFlush(event);
        return response(event);
    }

    private RegistrationFormConfiguration response(Event event) {
        return new RegistrationFormConfiguration(event.getRegistrationFields().stream()
            .map(RegistrationFormField::toResponse).toList());
    }

    private void invalid(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
