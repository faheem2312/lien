package com.lien.grocery.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stores", schema = "grocery")
public class Store {

    @Id
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 150)
    private String area;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Store() {}

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getArea() { return area; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}