package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.BaseCustomerContact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaseCustomerContactRepository extends JpaRepository<BaseCustomerContact, Long> {
    List<BaseCustomerContact> findByCustomerIdOrderByPrimaryContactDescIdAsc(Long customerId);
    void deleteByCustomerId(Long customerId);
}
