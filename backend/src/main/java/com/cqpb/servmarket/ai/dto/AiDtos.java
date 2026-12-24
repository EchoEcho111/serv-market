package com.cqpb.servmarket.ai.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;

public final class AiDtos {
    private AiDtos() {}

    public record LlmConfigUpdateRequest(
            @NotBlank String providerCode,
            String providerName,
            @NotBlank String baseUrl,
            String apiKey,
            @NotBlank String modelName,
            Double temperature,
            Boolean enabled
    ) {}

    public record LlmConfigView(
            String providerCode,
            String providerName,
            String baseUrl,
            String maskedApiKey,
            boolean hasApiKey,
            String modelName,
            Double temperature,
            boolean enabled,
            String activeEngineMode,
            List<Map<String, String>> presets
    ) {}

    public record ChatRequest(
            String sessionKey,
            @NotBlank String message,
            String domain
    ) {}

    public record CitationItem(
            String module,
            String label,
            String detail,
            String route
    ) {}

    public record ChatResponse(
            String sessionKey,
            String reply,
            String engineMode,
            String modelUsed,
            long latencyMs,
            List<CitationItem> citations,
            List<String> followUps
    ) {}

    public record PumpSelectionRequest(
            @NotBlank String requirement,
            Double flowRate,
            Double headLift,
            Double maxBudgetWan,
            String industry,
            Boolean preferStagnant
    ) {}

    public record BiBriefRequest(
            String areaName,
            String handlerDept,
            String focus
    ) {}

    public record CollectionLetterRequest(
            Long planId,
            String tone // FRIENDLY / FORMAL / LEGAL
    ) {}

    public record IotAiDiagnoseRequest(
            String equipmentNo,
            String extraSymptom
    ) {}
}
