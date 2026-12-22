package com.lien.partner.repository;

import com.lien.partner.domain.Vehicle;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {
    List<Vehicle> findByPartnerId(UUID partnerId);
    boolean existsByPlateNumber(String plateNumber);
}