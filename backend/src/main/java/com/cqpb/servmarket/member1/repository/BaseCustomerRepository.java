package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseCustomer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BaseCustomerRepository extends JpaRepository<BaseCustomer, Long> {
    Optional<BaseCustomer> findByCustomerName(String customerName);
}
