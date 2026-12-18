package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.AsReturnPump;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AsReturnPumpRepository extends JpaRepository<AsReturnPump, Long>, JpaSpecificationExecutor<AsReturnPump> {
}
