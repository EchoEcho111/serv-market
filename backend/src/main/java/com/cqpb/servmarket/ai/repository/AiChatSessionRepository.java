package com.cqpb.servmarket.ai.repository;

import com.cqpb.servmarket.ai.entity.AiChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiChatSessionRepository extends JpaRepository<AiChatSession, Long> {
    Optional<AiChatSession> findBySessionKey(String sessionKey);
    List<AiChatSession> findTop20ByUsernameOrderByUpdatedAtDescIdDesc(String username);
}
