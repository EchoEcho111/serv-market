package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StagnantItemStubRepository extends JpaRepository<StagnantItemStub, Long> {
    List<StagnantItemStub> findByStatus(String status);
}
