package com.eventmanagement.participant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RegistrationEmailSender {
    private static final Logger log = LoggerFactory.getLogger(RegistrationEmailSender.class);
    private final JavaMailSender sender;
    private final boolean enabled;
    private final String from;

    public RegistrationEmailSender(JavaMailSender sender, @Value("${app.mail.enabled:false}") boolean enabled,
                                   @Value("${spring.mail.username:}") String from) {
        this.sender = sender;
        this.enabled = enabled;
        this.from = from;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(RegistrationEmail email) {
        if (!enabled) return;
        try {
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email.email());
            message.setSubject("Registration Confirmed - " + email.eventName());
            var body = new StringBuilder("Thank you for registering!\n\n")
                .append("Participant email: ").append(email.email()).append('\n')
                .append("Event: ").append(email.eventName()).append('\n');
            if (email.date() != null) body.append("Date: ").append(email.date()).append('\n');
            if (email.startTime() != null) body.append("Start time: ").append(email.startTime()).append('\n');
            if (email.endTime() != null) body.append("End time: ").append(email.endTime()).append('\n');
            if (email.venue() != null && !email.venue().isBlank()) body.append("Venue: ").append(email.venue()).append('\n');
            if (email.location() != null && !email.location().isBlank()) body.append("Location: ").append(email.location()).append('\n');
            if (email.ticketName() != null && !email.ticketName().isBlank()
                    && !"No ticket category".equals(email.ticketName())) {
                body.append("Ticket category: ").append(email.ticketName()).append('\n');
            }
            body.append("Registration ID: ").append(email.registrationId()).append('\n');
            message.setText(body.toString());
            sender.send(message);
        } catch (RuntimeException exception) {
            // SMTP exception messages can include credentials or recipient information.
            log.warn("Registration confirmation email delivery failed ({})", exception.getClass().getSimpleName());
        }
    }
}
