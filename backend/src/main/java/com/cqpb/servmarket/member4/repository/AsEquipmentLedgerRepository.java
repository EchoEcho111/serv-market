package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsEquipmentLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface AsEquipmentLedgerRepository extends JpaRepository<AsEquipmentLedger, Long>, JpaSpecificationExecutor<AsEquipmentLedger> {
    boolean existsByEquipmentNo(String equipmentNo);
    Optional<AsEquipmentLedger> findByEquipmentNo(String equipmentNo);
    List<AsEquipmentLedger> findByContractNoOrderByEquipmentNoAsc(String contractNo);
}
