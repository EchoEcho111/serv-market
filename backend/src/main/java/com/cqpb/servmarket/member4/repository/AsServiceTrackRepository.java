package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsServiceTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsServiceTrackRepository extends JpaRepository<AsServiceTrack, Long> {
    List<AsServiceTrack> findByOrderIdOrderByTrackTimeDescIdDesc(Long orderId);
    List<AsServiceTrack> findByEquipmentNoOrderByTrackTimeDescIdDesc(String equipmentNo);
    long countByOrderId(Long orderId);
}
