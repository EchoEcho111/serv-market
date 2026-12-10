package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOpportunityStubRepository extends JpaRepository<SalesOpportunityStub, Long> {
    List<SalesOpportunityStub> findByStatusNot(String status);
}
