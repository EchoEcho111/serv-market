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
@Table(name = "ai_llm_config")
public class AiLlmConfig extends BaseAuditableEntity {

    @Column(name = "provider_code", nullable = false, length = 32)
    private String providerCode = "DEEPSEEK"; // DEEPSEEK / QWEN / ZHIPU / OPENAI / OLLAMA / CUSTOM

    @Column(name = "provider_name", nullable = false, length = 64)
    private String providerName = "DeepSeek";

    @Column(name = "base_url", nullable = false, length = 255)
    private String baseUrl = "https://api.deepseek.com/v1";

    @Column(name = "api_key", length = 255)
    private String apiKey = "";

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName = "deepseek-chat";

    @Column(nullable = false)
    private Double temperature = 0.35;

    @Column(nullable = false)
    private Boolean enabled = true;
}
