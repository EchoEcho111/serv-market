package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsServiceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AsServiceOrderRepository extends JpaRepository<AsServiceOrder, Long>, JpaSpecificationExecutor<AsServiceOrder> {
    boolean existsByOrderNo(String orderNo);
    List<AsServiceOrder> findByCustomerIdOrderByServiceTimeDescIdDesc(Long customerId);
    List<AsServiceOrder> findByEquipmentNoOrderByServiceTimeDescIdDesc(String equipmentNo);
}
