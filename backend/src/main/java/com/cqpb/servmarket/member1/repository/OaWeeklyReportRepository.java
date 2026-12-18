package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.OaWeeklyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OaWeeklyReportRepository extends JpaRepository<OaWeeklyReport, Long>, JpaSpecificationExecutor<OaWeeklyReport> {
}
