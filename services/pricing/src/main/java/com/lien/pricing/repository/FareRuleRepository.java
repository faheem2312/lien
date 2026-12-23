package com.lien.pricing.repository;

import com.lien.pricing.domain.FareRule;
import com.lien.pricing.domain.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FareRuleRepository extends JpaRepository<FareRule, VehicleType> {}