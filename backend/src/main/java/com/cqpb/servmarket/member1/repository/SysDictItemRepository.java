package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.SysDictItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SysDictItemRepository extends JpaRepository<SysDictItem, Long> {
    List<SysDictItem> findByDictTypeOrderBySortOrderAscIdAsc(String dictType);
    List<SysDictItem> findAllByOrderByDictTypeAscSortOrderAscIdAsc();
}
