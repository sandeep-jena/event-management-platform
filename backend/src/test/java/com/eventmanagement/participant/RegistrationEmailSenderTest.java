package com.eventmanagement.participant;

import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationEmailSenderTest {
    private static final RegistrationEmail EMAIL = new RegistrationEmail("participant@example.com", "Tech Fest",
        LocalDate.of(2027, 6, 1), LocalTime.of(9, 0), LocalTime.of(17, 0), "Hall", "Mumbai", "General", "registration-id");

    @Test void messageContainsConfirmationDetailsAndDisabledSendsNothing() {
        var mail = mock(JavaMailSender.class);
        new RegistrationEmailSender(mail, false, "sender@example.com").send(EMAIL);
        verifyNoInteractions(mail);
        new RegistrationEmailSender(mail, true, "sender@example.com").send(EMAIL);
        var captured = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captured.capture());
        assertEquals("Registration Confirmed - Tech Fest", captured.getValue().getSubject());
        assertTrue(captured.getValue().getText().contains("Ticket category: General\n"));
        for (String value : new String[]{"participant@example.com", "Tech Fest", "2027-06-01", "09:00", "17:00", "Hall", "Mumbai", "General", "registration-id", "Thank you"}) {
            assertTrue(captured.getValue().getText().contains(value));
        }
    }

    @Test void ticketlessEmailOmitsTicketLineAndPreservesOtherDetails() {
        var mail = mock(JavaMailSender.class);
        var sender = new RegistrationEmailSender(mail, true, "sender@example.com");
        sender.send(EMAIL);
        var captured = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captured.capture());
        String expected = captured.getValue().getText().replace("Ticket category: General\n", "");
        reset(mail);
        sender.send(new RegistrationEmail(EMAIL.email(), EMAIL.eventName(), EMAIL.date(), EMAIL.startTime(),
            EMAIL.endTime(), EMAIL.venue(), EMAIL.location(), "No ticket category", EMAIL.registrationId()));
        verify(mail).send(captured.capture());
        assertEquals(expected, captured.getValue().getText());
        assertFalse(captured.getValue().getText().contains("Ticket category:"));
    }

    @Configuration
    static class Config {
        @Bean static TransactionalEventListenerFactory listenerFactory() { return new TransactionalEventListenerFactory(); }
        @Bean JavaMailSender mail() { return mock(JavaMailSender.class); }
        @Bean RegistrationEmailSender sender(JavaMailSender mail) { return new RegistrationEmailSender(mail, true, "sender@example.com"); }
    }

    // A real Spring transaction lifecycle, without a database or SMTP connection.
    static class TestTransactions extends AbstractPlatformTransactionManager {
        boolean committed;
        protected Object doGetTransaction() { return new Object(); }
        protected void doBegin(Object transaction, TransactionDefinition definition) {}
        protected void doCommit(DefaultTransactionStatus status) { committed = true; }
        protected void doRollback(DefaultTransactionStatus status) {}
    }

    @Test void onlyCommitSendsAndSmtpFailureCannotUndoCommit() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            var mail = context.getBean(JavaMailSender.class);
            var manager = new TestTransactions();
            var transaction = new TransactionTemplate(manager);
            context.publishEvent(EMAIL);
            verifyNoInteractions(mail);
            transaction.executeWithoutResult(status -> {
                context.publishEvent(EMAIL);
                verifyNoInteractions(mail);
                status.setRollbackOnly();
            });
            verifyNoInteractions(mail);
            doThrow(new MailSendException("simulated failure")).when(mail).send(any(SimpleMailMessage.class));
            assertDoesNotThrow(() -> transaction.executeWithoutResult(status -> {
                context.publishEvent(EMAIL);
                verifyNoInteractions(mail);
            }));
            assertTrue(manager.committed);
            verify(mail).send(any(SimpleMailMessage.class));
        }
    }
}
