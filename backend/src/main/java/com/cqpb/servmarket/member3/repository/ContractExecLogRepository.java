package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.ContractExecLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractExecLogRepository extends JpaRepository<ContractExecLog, Long> {
    List<ContractExecLog> findByContractIdOrderByCreatedAtDescIdDesc(Long contractId);
}
