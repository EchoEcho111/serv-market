package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface BaseCustomerRepository extends JpaRepository<BaseCustomer, Long>, JpaSpecificationExecutor<BaseCustomer> {
    Optional<BaseCustomer> findByCustomerName(String customerName);
    Optional<BaseCustomer> findByCustomerNameIgnoreCase(String customerName);
    boolean existsByCustomerCode(String customerCode);
}
