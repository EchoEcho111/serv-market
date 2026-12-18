package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesOppAssignee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOppAssigneeRepository extends JpaRepository<SalesOppAssignee, Long> {
    List<SalesOppAssignee> findByOppIdOrderByIdAsc(Long oppId);
    boolean existsByOppIdAndUsername(Long oppId, String username);
    void deleteByOppId(Long oppId);
}
