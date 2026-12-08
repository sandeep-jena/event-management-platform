package com.eventmanagement.organization;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "organizations", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class Organization {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(nullable = false)
    private String phone;
    @Column(nullable = false)
    private String password;
    private String logoUrl;
    @Column(length = 2000)
    private String description;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Organization() {}

    public Organization(String name, String email, String phone, String password, String logoUrl, String description) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.logoUrl = logoUrl;
        this.description = description;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getPhone() { return phone; }
    public String getLogoUrl() { return logoUrl; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
