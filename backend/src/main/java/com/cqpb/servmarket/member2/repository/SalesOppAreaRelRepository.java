package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesOppAreaRel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOppAreaRelRepository extends JpaRepository<SalesOppAreaRel, Long> {
    List<SalesOppAreaRel> findByOppIdOrderByOriginAreaDescIdAsc(Long oppId);
    boolean existsByOppIdAndAreaName(Long oppId, String areaName);
    void deleteByOppId(Long oppId);
}
