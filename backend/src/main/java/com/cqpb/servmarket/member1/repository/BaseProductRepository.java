package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BaseProductRepository extends JpaRepository<BaseProduct, Long>, JpaSpecificationExecutor<BaseProduct> {
    boolean existsByProductCode(String productCode);
}
