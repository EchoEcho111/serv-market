package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.InvStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InvStockRepository extends JpaRepository<InvStock, Long>, JpaSpecificationExecutor<InvStock> {
}
