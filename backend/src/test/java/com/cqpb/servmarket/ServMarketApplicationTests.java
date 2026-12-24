package com.cqpb.servmarket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ServMarketApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndJwtProtectedEndpointsWork() throws Exception {
        mockMvc.perform(get("/api/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("UP"));

        String loginJson = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        JsonNode node = objectMapper.readTree(loginJson);
        String token = node.path("data").path("token").asText();
        assertThat(token).isNotBlank();

        String listJson = mockMvc.perform(get("/api/member3/contracts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(6))
                .andReturn().getResponse().getContentAsString();

        // 非事务环境实测合同详情序列化（防止 open-in-view=false 出现 LazyInitializationException）
        long firstId = objectMapper.readTree(listJson).path("data").path("records").get(0).path("id").asLong();
        mockMvc.perform(get("/api/member3/contracts/" + firstId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.perfRatios").isArray())
                .andExpect(jsonPath("$.data.approvalNodes").isArray())
                .andExpect(jsonPath("$.data.arPlans").isArray());

        mockMvc.perform(get("/api/member3/bi/full")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kpis.contractCount").value(6))
                .andExpect(jsonPath("$.data.kpis.overduePlanCount").value(3));

        // 验证大模型智能中枢（配置、RAG问答、选型降库、经营简报、催收函、IoT深度诊断）
        mockMvc.perform(get("/api/ai/config")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.presets.length()").value(6));

        mockMvc.perform(post("/api/ai/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"汇总当前逾期应收风险\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reply").isNotEmpty())
                .andExpect(jsonPath("$.data.citations").isArray());

        mockMvc.perform(post("/api/ai/pump-select")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requirement\":\"高压锅炉给水泵，流量320，扬程180\",\"flowRate\":320,\"headLift\":180,\"maxBudgetWan\":180}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recommendedProducts").isArray())
                .andExpect(jsonPath("$.data.matchedStagnants").isArray())
                .andExpect(jsonPath("$.data.analysisMarkdown").isNotEmpty());

        mockMvc.perform(post("/api/ai/bi-brief")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaName\":\"ALL\",\"handlerDept\":\"ALL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.briefMarkdown").isNotEmpty());

        mockMvc.perform(post("/api/ai/ar-collection-letter")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tone\":\"FORMAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.letterMarkdown").isNotEmpty());

        mockMvc.perform(post("/api/ai/iot-diagnose")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipmentNo\":\"ALL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.diagnosisMarkdown").isNotEmpty())
                .andExpect(jsonPath("$.data.workOrderDraft").isNotEmpty());
    }
}
