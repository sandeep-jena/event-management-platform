package com.eventmanagement.organization;

import java.time.Instant;

public record OrganizationResponse(Long id, String name, String email, String phone,
                                   String logoUrl, String description, Instant createdAt) {
    public static OrganizationResponse from(Organization organization) {
        return new OrganizationResponse(organization.getId(), organization.getName(), organization.getEmail(),
            organization.getPhone(), organization.getLogoUrl(), organization.getDescription(), organization.getCreatedAt());
    }
}
