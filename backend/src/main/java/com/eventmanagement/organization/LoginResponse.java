package com.eventmanagement.organization;

public record LoginResponse(String token, String tokenType, OrganizationResponse organization) {}
