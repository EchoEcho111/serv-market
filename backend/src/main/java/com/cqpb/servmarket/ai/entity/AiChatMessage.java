package com.cqpb.servmarket.ai.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ai_chat_message")
public class AiChatMessage extends BaseAuditableEntity {

    @Column(name = "session_key", nullable = false, length = 64)
    private String sessionKey;

    @Column(nullable = false, length = 16)
    private String role; // user / assistant

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "engine_mode", length = 32)
    private String engineMode; // LLM_LIVE / LOCAL_RAG

    @Column(name = "model_used", length = 128)
    private String modelUsed;

    @Column(name = "citations_json", length = 2000)
    private String citationsJson;
}
