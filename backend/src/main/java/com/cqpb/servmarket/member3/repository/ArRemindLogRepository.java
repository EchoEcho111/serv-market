package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.ArRemindLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArRemindLogRepository extends JpaRepository<ArRemindLog, Long> {
    List<ArRemindLog> findAllByOrderByAcknowledgedAscCreatedAtDesc();
    List<ArRemindLog> findByArPlanIdAndAcknowledgedFalse(Long arPlanId);
    boolean existsByArPlanIdAndRemindTypeAndAcknowledgedFalse(Long arPlanId, String remindType);
    long countByAcknowledgedFalse();
}
