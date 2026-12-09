package com.eventmanagement.participant;

public record RegistrationConfirmation(String registrationId, String eventName, Long ticketCategoryId,
                                       String ticketCategoryName) {}
