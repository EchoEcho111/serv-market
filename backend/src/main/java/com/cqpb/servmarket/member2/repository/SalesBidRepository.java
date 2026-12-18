package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesBid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface SalesBidRepository extends JpaRepository<SalesBid, Long>, JpaSpecificationExecutor<SalesBid> {
    List<SalesBid> findAllByOrderByIdDesc();
    List<SalesBid> findByOppId(Long oppId);
    boolean existsByBidNo(String bidNo);
}
