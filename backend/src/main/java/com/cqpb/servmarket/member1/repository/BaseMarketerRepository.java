package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseMarketer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface BaseMarketerRepository extends JpaRepository<BaseMarketer, Long>, JpaSpecificationExecutor<BaseMarketer> {
    List<BaseMarketer> findByAreaName(String areaName);
    long countByAreaName(String areaName);
    boolean existsByEmpCode(String empCode);
}
