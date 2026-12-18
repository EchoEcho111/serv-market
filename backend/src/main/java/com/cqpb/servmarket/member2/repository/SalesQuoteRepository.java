package com.cqpb.servmarket.member2.repository;

import com.cqpb.servmarket.member2.entity.SalesQuote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface SalesQuoteRepository extends JpaRepository<SalesQuote, Long>, JpaSpecificationExecutor<SalesQuote> {
    List<SalesQuote> findAllByOrderByQuoteDateDescIdDesc();
    List<SalesQuote> findByOppIdOrderByQuoteDateDescIdDesc(Long oppId);
    boolean existsByQuoteNo(String quoteNo);
}
