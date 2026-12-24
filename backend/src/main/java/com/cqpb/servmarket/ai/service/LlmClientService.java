package com.cqpb.servmarket.ai.service;

import com.cqpb.servmarket.ai.dto.AiDtos;
import com.cqpb.servmarket.ai.entity.AiLlmConfig;
import com.cqpb.servmarket.ai.repository.AiLlmConfigRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
public class LlmClientService {

    private static final Logger log = LoggerFactory.getLogger(LlmClientService.class);

    public record LlmCallResult(
            boolean liveLlm,
            String content,
            String modelUsed,
            long latencyMs,
            String fallbackReason
    ) {}

    private final AiLlmConfigRepository configRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.ai.provider-code:DEEPSEEK}")
    private String defaultProviderCode;

    @Value("${app.ai.base-url:https://api.deepseek.com/v1}")
    private String defaultBaseUrl;

    @Value("${app.ai.api-key:}")
    private String defaultApiKey;

    @Value("${app.ai.model:deepseek-chat}")
    private String defaultModel;

    @Value("${app.ai.temperature:0.35}")
    private Double defaultTemperature;

    public LlmClientService(AiLlmConfigRepository configRepository, ObjectMapper objectMapper) {
        this.configRepository = configRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public List<Map<String, String>> getProviderPresets() {
        return List.of(
                Map.of("code", "DEEPSEEK", "name", "DeepSeek 深度求索", "baseUrl", "https://api.deepseek.com/v1", "model", "deepseek-chat"),
                Map.of("code", "QWEN", "name", "通义千问 Qwen (DashScope)", "baseUrl", "https://dashscope.aliyuncs.com/compatible-mode/v1", "model", "qwen-plus"),
                Map.of("code", "ZHIPU", "name", "智谱 GLM", "baseUrl", "https://open.bigmodel.cn/api/paas/v4", "model", "glm-4-flash"),
                Map.of("code", "SILICONFLOW", "name", "硅基流动 SiliconFlow", "baseUrl", "https://api.siliconflow.cn/v1", "model", "Qwen/Qwen2.5-7B-Instruct"),
                Map.of("code", "OPENAI", "name", "OpenAI / 兼容代理", "baseUrl", "https://api.openai.com/v1", "model", "gpt-4o-mini"),
                Map.of("code", "OLLAMA", "name", "本地 Ollama（免 Key）", "baseUrl", "http://localhost:11434/v1", "model", "qwen2.5:7b")
        );
    }

    @Transactional
    public AiLlmConfig getOrInitConfig() {
        return configRepository.findTopByOrderByIdAsc().orElseGet(() -> {
            AiLlmConfig cfg = new AiLlmConfig();
            cfg.setProviderCode(defaultProviderCode);
            cfg.setProviderName(resolveProviderName(defaultProviderCode));
            cfg.setBaseUrl(defaultBaseUrl);
            cfg.setApiKey(defaultApiKey != null ? defaultApiKey : "");
            cfg.setModelName(defaultModel);
            cfg.setTemperature(defaultTemperature != null ? defaultTemperature : 0.35);
            cfg.setEnabled(true);
            return configRepository.save(cfg);
        });
    }

    @Transactional
    public AiDtos.LlmConfigView getConfigView() {
        return toView(getOrInitConfig());
    }

    @Transactional
    public AiDtos.LlmConfigView updateConfig(AiDtos.LlmConfigUpdateRequest req) {
        AiLlmConfig cfg = getOrInitConfig();
        String code = req.providerCode().trim().toUpperCase();
        cfg.setProviderCode(code);
        cfg.setProviderName(StringUtils.hasText(req.providerName()) ? req.providerName().trim() : resolveProviderName(code));
        cfg.setBaseUrl(req.baseUrl().trim());
        cfg.setModelName(req.modelName().trim());
        if (req.temperature() != null) {
            cfg.setTemperature(Math.max(0.0, Math.min(1.5, req.temperature())));
        }
        if (req.enabled() != null) {
            cfg.setEnabled(req.enabled());
        }
        // Only overwrite API key if user supplied a new non-masked value, or explicitly cleared with "__CLEAR__"
        if ("__CLEAR__".equals(req.apiKey())) {
            cfg.setApiKey("");
        } else if (StringUtils.hasText(req.apiKey()) && !req.apiKey().contains("****")) {
            cfg.setApiKey(req.apiKey().trim());
        }
        return toView(configRepository.save(cfg));
    }

    public boolean canCallLiveLlm(AiLlmConfig cfg) {
        if (cfg == null || !Boolean.TRUE.equals(cfg.getEnabled()) || !StringUtils.hasText(cfg.getBaseUrl())) {
            return false;
        }
        boolean isLocal = "OLLAMA".equalsIgnoreCase(cfg.getProviderCode())
                || cfg.getBaseUrl().contains("localhost")
                || cfg.getBaseUrl().contains("127.0.0.1");
        return isLocal || StringUtils.hasText(cfg.getApiKey());
    }

    public Map<String, Object> testConnectivity() {
        AiLlmConfig cfg = getOrInitConfig();
        if (!canCallLiveLlm(cfg)) {
            return Map.of(
                    "connected", false,
                    "engineMode", "LOCAL_RAG",
                    "message", "当前未配置云端 API Key（或未启用），系统正使用内置业务智能引擎（LOCAL_RAG），填好 Key 或启动本地 Ollama 即可无缝切换大模型。"
            );
        }
        long start = System.currentTimeMillis();
        try {
            List<Map<String, String>> msgs = List.of(
                    Map.of("role", "system", "content", "你是连通性测试助手，请用不超过12个字回复“连接成功”。"),
                    Map.of("role", "user", "content", "测试")
            );
            String reply = callSyncRaw(cfg, msgs, 32);
            long elapsed = System.currentTimeMillis() - start;
            return Map.of(
                    "connected", true,
                    "engineMode", "LLM_LIVE",
                    "model", cfg.getModelName(),
                    "latencyMs", elapsed,
                    "reply", reply,
                    "message", "大模型连通成功（" + cfg.getModelName() + "，" + elapsed + "ms）"
            );
        } catch (Exception ex) {
            long elapsed = System.currentTimeMillis() - start;
            return Map.of(
                    "connected", false,
                    "engineMode", "LOCAL_RAG",
                    "latencyMs", elapsed,
                    "message", "连接失败，已自动保护性回退至本地业务智能引擎：" + ex.getMessage()
            );
        }
    }

    /**
     * 同步调用大模型；若未配置 Key 或调用失败，自动返回 liveLlm=false 由上层业务增强引擎接管。
     */
    public LlmCallResult complete(String systemPrompt, List<Map<String, String>> historyAndUser, int maxTokens) {
        AiLlmConfig cfg = getOrInitConfig();
        long start = System.currentTimeMillis();
        if (!canCallLiveLlm(cfg)) {
            return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", System.currentTimeMillis() - start, "未配置远程大模型密钥");
        }
        try {
            java.util.ArrayList<Map<String, String>> messages = new java.util.ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.addAll(historyAndUser);
            String content = callSyncRaw(cfg, messages, maxTokens);
            long elapsed = System.currentTimeMillis() - start;
            if (!StringUtils.hasText(content)) {
                return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", elapsed, "大模型返回空内容");
            }
            return new LlmCallResult(true, content.trim(), cfg.getModelName(), elapsed, null);
        } catch (Exception ex) {
            log.warn("LLM sync call failed, falling back to local RAG engine: {}", ex.getMessage());
            return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", System.currentTimeMillis() - start, ex.getMessage());
        }
    }

    /**
     * 流式调用大模型（OpenAI SSE 协议），逐段回调 onDelta；失败时返回 liveLlm=false。
     */
    public LlmCallResult streamComplete(String systemPrompt,
                                        List<Map<String, String>> historyAndUser,
                                        int maxTokens,
                                        Consumer<String> onDelta) {
        AiLlmConfig cfg = getOrInitConfig();
        long start = System.currentTimeMillis();
        if (!canCallLiveLlm(cfg)) {
            return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", System.currentTimeMillis() - start, "未配置远程大模型密钥");
        }
        try {
            java.util.ArrayList<Map<String, String>> messages = new java.util.ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.addAll(historyAndUser);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", cfg.getModelName());
            body.put("messages", messages);
            body.put("temperature", cfg.getTemperature() != null ? cfg.getTemperature() : 0.35);
            body.put("max_tokens", maxTokens);
            body.put("stream", true);

            HttpRequest req = buildRequest(cfg, objectMapper.writeValueAsString(body));
            HttpResponse<InputStream> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                String errText = new String(resp.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new RuntimeException("HTTP " + resp.statusCode() + ": " + truncate(errText, 180));
            }

            StringBuilder full = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) continue;
                    String payload = line.substring(5).trim();
                    if (payload.isEmpty() || "[DONE]".equals(payload)) continue;
                    JsonNode root = objectMapper.readTree(payload);
                    JsonNode choices = root.path("choices");
                    if (choices.isArray() && !choices.isEmpty()) {
                        String delta = choices.get(0).path("delta").path("content").asText("");
                        if (!delta.isEmpty()) {
                            full.append(delta);
                            onDelta.accept(delta);
                        }
                    }
                }
            }
            long elapsed = System.currentTimeMillis() - start;
            if (full.isEmpty()) {
                return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", elapsed, "流式返回为空");
            }
            return new LlmCallResult(true, full.toString(), cfg.getModelName(), elapsed, null);
        } catch (Exception ex) {
            log.warn("LLM stream call failed, falling back to local RAG engine: {}", ex.getMessage());
            return new LlmCallResult(false, null, "CQPB-LocalRAG-v1", System.currentTimeMillis() - start, ex.getMessage());
        }
    }

    private String callSyncRaw(AiLlmConfig cfg, List<Map<String, String>> messages, int maxTokens) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", cfg.getModelName());
        body.put("messages", messages);
        body.put("temperature", cfg.getTemperature() != null ? cfg.getTemperature() : 0.35);
        body.put("max_tokens", maxTokens);
        body.put("stream", false);

        HttpRequest req = buildRequest(cfg, objectMapper.writeValueAsString(body));
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new RuntimeException("HTTP " + resp.statusCode() + ": " + truncate(resp.body(), 180));
        }
        JsonNode root = objectMapper.readTree(resp.body());
        return root.path("choices").path(0).path("message").path("content").asText("");
    }

    private HttpRequest buildRequest(AiLlmConfig cfg, String jsonBody) {
        String endpoint = normalizeEndpoint(cfg.getBaseUrl());
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));
        if (StringUtils.hasText(cfg.getApiKey())) {
            builder.header("Authorization", "Bearer " + cfg.getApiKey().trim());
        }
        return builder.build();
    }

    private String normalizeEndpoint(String baseUrl) {
        String u = baseUrl.trim();
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        if (u.endsWith("/chat/completions")) {
            return u;
        }
        return u + "/chat/completions";
    }

    private AiDtos.LlmConfigView toView(AiLlmConfig cfg) {
        String key = cfg.getApiKey();
        boolean hasKey = StringUtils.hasText(key);
        String masked = "";
        if (hasKey) {
            masked = key.length() <= 8 ? "****" : key.substring(0, 4) + "****" + key.substring(key.length() - 4);
        }
        String mode = canCallLiveLlm(cfg) ? "LLM_LIVE" : "LOCAL_RAG";
        return new AiDtos.LlmConfigView(
                cfg.getProviderCode(),
                cfg.getProviderName(),
                cfg.getBaseUrl(),
                masked,
                hasKey,
                cfg.getModelName(),
                cfg.getTemperature(),
                Boolean.TRUE.equals(cfg.getEnabled()),
                mode,
                getProviderPresets()
        );
    }

    private String resolveProviderName(String code) {
        return switch (code == null ? "" : code.toUpperCase()) {
            case "DEEPSEEK" -> "DeepSeek 深度求索";
            case "QWEN" -> "通义千问 Qwen";
            case "ZHIPU" -> "智谱 GLM";
            case "SILICONFLOW" -> "硅基流动 SiliconFlow";
            case "OPENAI" -> "OpenAI";
            case "OLLAMA" -> "本地 Ollama";
            default -> "自定义 OpenAI 兼容模型";
        };
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
