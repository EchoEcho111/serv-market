package com.cqpb.servmarket.member1.repository;

import com.cqpb.servmarket.member1.entity.OaCompanyInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OaCompanyInfoRepository extends JpaRepository<OaCompanyInfo, Long>, JpaSpecificationExecutor<OaCompanyInfo> {
}
