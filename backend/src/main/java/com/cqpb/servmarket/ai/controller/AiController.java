package com.cqpb.servmarket.ai.controller;

import com.cqpb.servmarket.ai.dto.AiDtos;
import com.cqpb.servmarket.ai.entity.AiChatSession;
import com.cqpb.servmarket.ai.service.AiIntelligenceService;
import com.cqpb.servmarket.ai.service.LlmClientService;
import com.cqpb.servmarket.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Tag(name = "99-大模型智能中枢（水泵智脑）")
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final LlmClientService llmClientService;
    private final AiIntelligenceService aiService;

    public AiController(LlmClientService llmClientService, AiIntelligenceService aiService) {
        this.llmClientService = llmClientService;
        this.aiService = aiService;
    }

    @Operation(summary = "获取当前大模型接入配置与预设列表")
    @GetMapping("/config")
    public ApiResponse<AiDtos.LlmConfigView> getConfig() {
        return ApiResponse.ok(llmClientService.getConfigView());
    }

    @Operation(summary = "更新大模型接入配置（支持热切换 DeepSeek / 通义千问 / 智谱 / OpenAI / Ollama）")
    @PutMapping("/config")
    public ApiResponse<AiDtos.LlmConfigView> updateConfig(@Valid @RequestBody AiDtos.LlmConfigUpdateRequest req) {
        return ApiResponse.ok("大模型配置已更新", llmClientService.updateConfig(req));
    }

    @Operation(summary = "测试大模型 API 连通性")
    @PostMapping("/config/test")
    public ApiResponse<Map<String, Object>> testConfig() {
        return ApiResponse.ok(llmClientService.testConnectivity());
    }

    @Operation(summary = "获取下拉选项（待催收应收计划与4S设备台账）")
    @GetMapping("/quick-options")
    public ApiResponse<Map<String, Object>> quickOptions() {
        return ApiResponse.ok(aiService.getQuickOptions());
    }

    @Operation(summary = "获取当前用户的 AI 对话会话列表")
    @GetMapping("/sessions")
    public ApiResponse<List<AiChatSession>> listSessions(Authentication auth) {
        String username = auth != null ? auth.getName() : "admin";
        return ApiResponse.ok(aiService.listSessions(username));
    }

    @Operation(summary = "获取指定会话的消息历史")
    @GetMapping("/sessions/{sessionKey}/messages")
    public ApiResponse<List<Map<String, Object>>> getMessages(@PathVariable String sessionKey) {
        return ApiResponse.ok(aiService.getSessionMessages(sessionKey));
    }

    @Operation(summary = "删除指定会话及其消息")
    @DeleteMapping("/sessions/{sessionKey}")
    public ApiResponse<Void> deleteSession(@PathVariable String sessionKey) {
        aiService.deleteSession(sessionKey);
        return ApiResponse.ok("会话已删除", null);
    }

    @Operation(summary = "全域经营智脑问答（同步）")
    @PostMapping("/chat")
    public ApiResponse<AiDtos.ChatResponse> chat(Authentication auth, @Valid @RequestBody AiDtos.ChatRequest req) {
        String username = auth != null ? auth.getName() : "admin";
        return ApiResponse.ok(aiService.chat(username, req));
    }

    @Operation(summary = "全域经营智脑问答（SSE 流式推送）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(Authentication auth, @Valid @RequestBody AiDtos.ChatRequest req) {
        String username = auth != null ? auth.getName() : "admin";
        return aiService.streamChat(username, req);
    }

    @Operation(summary = "智能泵型选型与呆滞降库匹配")
    @PostMapping("/pump-select")
    public ApiResponse<Map<String, Object>> pumpSelect(@Valid @RequestBody AiDtos.PumpSelectionRequest req) {
        return ApiResponse.ok(aiService.recommendPumpAndStagnant(req));
    }

    @Operation(summary = "一键生成经营决策 AI 复盘简报")
    @PostMapping("/bi-brief")
    public ApiResponse<Map<String, Object>> biBrief(@RequestBody(required = false) AiDtos.BiBriefRequest req) {
        AiDtos.BiBriefRequest safeReq = req != null ? req : new AiDtos.BiBriefRequest("ALL", "ALL", null);
        return ApiResponse.ok(aiService.generateBiBrief(safeReq));
    }

    @Operation(summary = "智能生成应收账款催收函与沟通话术")
    @PostMapping("/ar-collection-letter")
    public ApiResponse<Map<String, Object>> collectionLetter(@RequestBody(required = false) AiDtos.CollectionLetterRequest req) {
        AiDtos.CollectionLetterRequest safeReq = req != null ? req : new AiDtos.CollectionLetterRequest(null, null);
        return ApiResponse.ok(aiService.generateCollectionLetter(safeReq));
    }

    @Operation(summary = "IoT 泵组大模型深度联合故障诊断与排故 SOP")
    @PostMapping("/iot-diagnose")
    public ApiResponse<Map<String, Object>> iotDiagnose(@RequestBody(required = false) AiDtos.IotAiDiagnoseRequest req) {
        AiDtos.IotAiDiagnoseRequest safeReq = req != null ? req : new AiDtos.IotAiDiagnoseRequest("ALL", null);
        return ApiResponse.ok(aiService.diagnoseIotWithAi(safeReq));
    }
}
