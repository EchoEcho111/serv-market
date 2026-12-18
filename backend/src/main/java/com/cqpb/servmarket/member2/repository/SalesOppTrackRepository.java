package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesOppTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOppTrackRepository extends JpaRepository<SalesOppTrack, Long> {
    List<SalesOppTrack> findByOppIdOrderByVisitTimeDescIdDesc(Long oppId);
    long countByOppId(Long oppId);
    void deleteByOppId(Long oppId);
}
