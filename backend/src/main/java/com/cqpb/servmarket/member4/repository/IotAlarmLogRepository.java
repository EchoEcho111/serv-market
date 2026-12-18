package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.IotAlarmLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IotAlarmLogRepository extends JpaRepository<IotAlarmLog, Long> {
    List<IotAlarmLog> findAllByOrderByAlarmTimeDescIdDesc();
    List<IotAlarmLog> findByAckStatusOrderByAlarmTimeDescIdDesc(String ackStatus);
    long countByAckStatus(String ackStatus);
}
