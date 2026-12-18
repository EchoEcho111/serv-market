package com.cqpb.servmarket.member4.repository;

import com.cqpb.servmarket.member4.entity.IotAnalysisModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IotAnalysisModelRepository extends JpaRepository<IotAnalysisModel, Long> {
    List<IotAnalysisModel> findAllByOrderByClassifyTypeAscIdAsc();
}
