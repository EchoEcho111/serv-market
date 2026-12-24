package com.cqpb.servmarket.ai.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ai_chat_session")
public class AiChatSession extends BaseAuditableEntity {

    @Column(name = "session_key", nullable = false, unique = true, length = 64)
    private String sessionKey;

    @Column(nullable = false, length = 64)
    private String username;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 32)
    private String domain = "ALL";
}
