package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseSalesArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BaseSalesAreaRepository extends JpaRepository<BaseSalesArea, Long> {
    List<BaseSalesArea> findAllByOrderByParentDeptAscIdAsc();
    Optional<BaseSalesArea> findByAreaName(String areaName);
    boolean existsByAreaCode(String areaCode);
    boolean existsByAreaName(String areaName);
}
