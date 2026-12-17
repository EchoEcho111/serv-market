package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.ArReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArReceiptRepository extends JpaRepository<ArReceipt, Long> {
    List<ArReceipt> findByContractIdOrderByReceiveDateDescIdDesc(Long contractId);
    List<ArReceipt> findAllByOrderByReceiveDateDescIdDesc();
}
