package com.cqpb.servmarket.member3.repository;

import com.cqpb.servmarket.member3.entity.Contract;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long>, JpaSpecificationExecutor<Contract> {

    Optional<Contract> findByContractNo(String contractNo);

    List<Contract> findByCustomerId(Long customerId);

    @EntityGraph(attributePaths = {"execProgress"})
    List<Contract> findAllByOrderByIdDesc();
}
