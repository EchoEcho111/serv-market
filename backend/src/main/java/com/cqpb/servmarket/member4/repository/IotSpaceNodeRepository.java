package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.IotSpaceNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IotSpaceNodeRepository extends JpaRepository<IotSpaceNode, Long> {
    List<IotSpaceNode> findAllByOrderBySortOrderAscIdAsc();
    boolean existsByNodeCode(String nodeCode);
}
