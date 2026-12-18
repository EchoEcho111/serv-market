package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface SalesVisitRepository extends JpaRepository<SalesVisit, Long>, JpaSpecificationExecutor<SalesVisit> {
    List<SalesVisit> findByCustomerIdOrderByVisitDateDescIdDesc(Long customerId);
    boolean existsByVisitNo(String visitNo);
}
