package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsMaintPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface AsMaintPlanRepository extends JpaRepository<AsMaintPlan, Long>, JpaSpecificationExecutor<AsMaintPlan> {
    Optional<AsMaintPlan> findByPlanScopeAndProductCategory(String planScope, String productCategory);
    List<AsMaintPlan> findByActiveTrueOrderByNextDueDateAscIdAsc();
}
