package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.IotMeterPoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IotMeterPointRepository extends JpaRepository<IotMeterPoint, Long> {
    List<IotMeterPoint> findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();
    List<IotMeterPoint> findByEquipmentNoOrderByPointTypeAscIdAsc(String equipmentNo);
    List<IotMeterPoint> findByPointType(String pointType);
    Optional<IotMeterPoint> findByPointCode(String pointCode);
    boolean existsByMeterCode(String meterCode);
    boolean existsByPointCode(String pointCode);
}
