package com.cqpb.servmarket.ai.repository;

import com.cqpb.servmarket.ai.entity.AiLlmConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiLlmConfigRepository extends JpaRepository<AiLlmConfig, Long> {
    Optional<AiLlmConfig> findTopByOrderByIdAsc();
}
