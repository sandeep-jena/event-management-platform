package com.eventmanagement.ticket;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ticket_categories")
public class TicketCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private Long version;
    @Column(nullable = false)
    private String name;
    @Column(length = 2000)
    private String description;
    @Column(nullable = false)
    private int capacity;

    public TicketCategory() {}

    public Long getId() { return id; }
    public int getCapacity() { return capacity; }

    public void update(TicketConfiguration.Category category) {
        name = category.name().strip();
        description = category.description();
        capacity = category.capacity();
    }

    public TicketConfiguration.Category toResponse() {
        return new TicketConfiguration.Category(id, name, description, capacity, BigDecimal.ZERO);
    }
}
