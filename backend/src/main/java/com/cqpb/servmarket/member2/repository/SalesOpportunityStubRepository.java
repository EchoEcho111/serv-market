package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface SalesOpportunityStubRepository extends JpaRepository<SalesOpportunityStub, Long>, JpaSpecificationExecutor<SalesOpportunityStub> {
    List<SalesOpportunityStub> findByStatusNot(String status);
    Optional<SalesOpportunityStub> findByOppNo(String oppNo);
    List<SalesOpportunityStub> findByCustomerId(Long customerId);
}
