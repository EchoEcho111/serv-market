package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesPriceBook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalesPriceBookRepository extends JpaRepository<SalesPriceBook, Long> {
    List<SalesPriceBook> findByDeptCodeAndProductTypeOrderByIdAsc(String deptCode, String productType);
    List<SalesPriceBook> findByDeptCodeOrderByProductTypeAscIdAsc(String deptCode);
    Optional<SalesPriceBook> findByDeptCodeAndProductCode(String deptCode, String productCode);
}
