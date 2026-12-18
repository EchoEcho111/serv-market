package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseTransferLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaseTransferLogRepository extends JpaRepository<BaseTransferLog, Long> {
    List<BaseTransferLog> findAllByOrderByTransferTimeDescIdDesc();
}
