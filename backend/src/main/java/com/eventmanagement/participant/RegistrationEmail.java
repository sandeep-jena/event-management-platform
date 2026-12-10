package com.eventmanagement.participant;

import java.time.LocalDate;
import java.time.LocalTime;

public record RegistrationEmail(String email, String eventName, LocalDate date, LocalTime startTime,
    LocalTime endTime, String venue, String location, String ticketName, String registrationId) {}
