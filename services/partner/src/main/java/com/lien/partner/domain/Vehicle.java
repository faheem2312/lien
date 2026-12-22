package com.lien.partner.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vehicles", schema = "partner")
public class Vehicle {

    @Id
    private UUID id;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    @Column(name = "plate_number", nullable = false, unique = true, length = 30)
    private String plateNumber;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Column(name = "max_weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxWeightKg;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Vehicle() {}

    public Vehicle(UUID id, UUID partnerId, VehicleType vehicleType, String plateNumber, String modelName, BigDecimal maxWeightKg) {
        this.id = id;
        this.partnerId = partnerId;
        this.vehicleType = vehicleType;
        this.plateNumber = plateNumber.trim().toUpperCase();
        this.modelName = modelName.trim();
        this.maxWeightKg = maxWeightKg;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPartnerId() { return partnerId; }
    public VehicleType getVehicleType() { return vehicleType; }
    public String getPlateNumber() { return plateNumber; }
    public String getModelName() { return modelName; }
    public BigDecimal getMaxWeightKg() { return maxWeightKg; }
    public Instant getCreatedAt() { return createdAt; }
}