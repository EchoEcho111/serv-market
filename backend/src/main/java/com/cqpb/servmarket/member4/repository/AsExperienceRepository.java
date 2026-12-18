package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsExperience;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AsExperienceRepository extends JpaRepository<AsExperience, Long>, JpaSpecificationExecutor<AsExperience> {
    List<AsExperience> findTop5ByDeviceTypeContainingIgnoreCaseOrderByCaseDateDesc(String deviceType);
}
