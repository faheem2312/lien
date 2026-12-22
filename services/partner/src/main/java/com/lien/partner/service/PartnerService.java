package com.lien.partner.service;

import com.lien.partner.api.PartnerDtos.*;
import com.lien.partner.domain.Partner;
import com.lien.partner.domain.Vehicle;
import com.lien.partner.repository.PartnerRepository;
import com.lien.partner.repository.VehicleRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PartnerService {

    private final PartnerRepository partnerRepository;
    private final VehicleRepository vehicleRepository;

    public PartnerService(PartnerRepository partnerRepository, VehicleRepository vehicleRepository) {
        this.partnerRepository = partnerRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional
    public PartnerResponse onboard(UUID accountId, OnboardPartnerRequest req) {
        if (partnerRepository.existsByAccountId(accountId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Partner profile already exists for this account");
        }
        String normalizedPlate = req.plateNumber().trim().toUpperCase();
        if (vehicleRepository.existsByPlateNumber(normalizedPlate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A vehicle with this plate number is already registered");
        }

        Partner partner = new Partner(UUID.randomUUID(), accountId, req.displayName(), req.phone());
        partnerRepository.save(partner);

        Vehicle vehicle = new Vehicle(
                UUID.randomUUID(), partner.getId(), req.vehicleType(),
                normalizedPlate, req.modelName(), req.maxWeightKg()
        );
        vehicleRepository.save(vehicle);

        return PartnerResponse.from(partner, List.of(vehicle));
    }

    @Transactional(readOnly = true)
    public PartnerResponse getMine(UUID accountId) {
        Partner partner = partnerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partner profile not found"));
        return PartnerResponse.from(partner, vehicleRepository.findByPartnerId(partner.getId()));
    }

    @Transactional
    public PartnerResponse setAvailability(UUID accountId, boolean online) {
        Partner partner = partnerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partner profile not found"));
        try {
            partner.updateAvailability(online);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
        return PartnerResponse.from(partner, vehicleRepository.findByPartnerId(partner.getId()));
    }

    @Transactional
    public PartnerResponse approve(UUID partnerId) {
        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partner not found"));
        partner.approve();
        return PartnerResponse.from(partner, vehicleRepository.findByPartnerId(partner.getId()));
    }

    @Transactional
    public PartnerResponse reject(UUID partnerId, String reason) {
        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partner not found"));
        partner.reject(reason);
        return PartnerResponse.from(partner, vehicleRepository.findByPartnerId(partner.getId()));
    }
}