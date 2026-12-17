package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.ContractApprovalNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractApprovalNodeRepository extends JpaRepository<ContractApprovalNode, Long> {
    List<ContractApprovalNode> findByContractIdAndRoundNoOrderByLevelOrderAscIdAsc(Long contractId, Integer roundNo);
    List<ContractApprovalNode> findByApproverUsernameAndStatus(String approverUsername, String status);
}
