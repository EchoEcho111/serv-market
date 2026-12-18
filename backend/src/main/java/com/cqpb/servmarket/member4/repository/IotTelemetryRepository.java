package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.IotTelemetry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface IotTelemetryRepository extends JpaRepository<IotTelemetry, Long> {
    List<IotTelemetry> findByPointCodeOrderByCollectTimeAscIdAsc(String pointCode);
    List<IotTelemetry> findByPointCodeAndCollectTimeAfterOrderByCollectTimeAscIdAsc(String pointCode, LocalDateTime after);
    List<IotTelemetry> findByPointCodeInAndCollectTimeAfterOrderByCollectTimeAscIdAsc(List<String> pointCodes, LocalDateTime after);
}
