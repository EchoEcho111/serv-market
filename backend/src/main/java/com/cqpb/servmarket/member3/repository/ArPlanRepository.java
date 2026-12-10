package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.ArPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ArPlanRepository extends JpaRepository<ArPlan, Long>, JpaSpecificationExecutor<ArPlan> {

    List<ArPlan> findByContractIdOrderByDueDateAscStageNoAsc(Long contractId);

    List<ArPlan> findAllByOrderByDueDateAscIdAsc();

    long countByArStatus(String arStatus);
}
