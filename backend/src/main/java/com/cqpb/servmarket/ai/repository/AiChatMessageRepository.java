package com.cqpb.servmarket.ai.repository;

import com.cqpb.servmarket.ai.entity.AiChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiChatMessageRepository extends JpaRepository<AiChatMessage, Long> {
    List<AiChatMessage> findBySessionKeyOrderByIdAsc(String sessionKey);
    void deleteBySessionKey(String sessionKey);
}
