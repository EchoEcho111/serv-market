package com.cqpb.servmarket;

import com.cqpb.servmarket.member1.entity.BaseMarketer;
import com.cqpb.servmarket.member1.repository.BaseMarketerRepository;
import com.cqpb.servmarket.member1.repository.BaseTransferLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Member1BusinessTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BaseMarketerRepository marketerRepository;

    @Autowired
    private BaseTransferLogRepository transferLogRepository;

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    @Test
    void seededMember1EndpointsAndCustomer360WorkWithoutOpenInView() throws Exception {
        String adminToken = login("admin");

        String custJson = mockMvc.perform(get("/api/member1/customers/search")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
                .andReturn().getResponse().getContentAsString();
        long firstCustId = objectMapper.readTree(custJson).path("data").path("records").get(0).path("id").asLong();

        // 客户360°跨成员聚合视图（关键人物 + 商机 + 合同 + 应收计划，无懒加载异常）
        mockMvc.perform(get("/api/member1/customers/" + firstCustId + "/aggregate")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contacts.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.contracts.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.arPlans.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/member1/areas").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/api/member1/products").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(9)));

        mockMvc.perform(get("/api/member1/company-info").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));
    }

    @Test
    @Transactional
    void customerUniquenessAndBatchTransferTransactionFlow() throws Exception {
        String adminToken = login("admin");

        // M1-UT-02：首次新建客户成功，重复名称强制拦截
        mockMvc.perform(post("/api/member1/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerName", "重庆测试泵业集团有限责任公司",
                                "areaName", "西南片区",
                                "industry", "石油化工",
                                "creditLevel", "AA"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerCode").isNotEmpty());

        mockMvc.perform(post("/api/member1/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerName", "  重庆测试泵业集团有限责任公司  ",
                                "areaName", "华东片区"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("唯一性校验")));

        // M1-UT-03：事务内批量调动西南片区营销人员至华东片区并记录调动日志
        List<BaseMarketer> swList = marketerRepository.findByAreaName("西南片区");
        assertThat(swList.size()).isGreaterThanOrEqualTo(2);
        List<Long> ids = swList.subList(0, 2).stream().map(BaseMarketer::getId).toList();
        long beforeLogs = transferLogRepository.count();

        mockMvc.perform(post("/api/member1/marketers/batch-transfer")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marketerIds", ids,
                                "targetAreaName", "华东片区",
                                "reason", "单元测试批量支援华东核电项目"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        assertThat(transferLogRepository.count()).isEqualTo(beforeLogs + 2);
        for (Long id : ids) {
            assertThat(marketerRepository.findById(id).orElseThrow().getAreaName()).isEqualTo("华东片区");
        }
    }

    @Test
    @Transactional
    void oaWeeklyReportRoleIsolationAndCsvExport() throws Exception {
        String clerkToken = login("sales_clerk");
        String leadToken = login("exec_lead");

        // M1-UT-04：普通员工新增并提交周报
        String created = mockMvc.perform(post("/api/member1/weekly-reports")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reportDate", LocalDate.now().toString(),
                                "reportTitle", "测试周报-销售内勤",
                                "thisWeekSummary", "完成客户档案核对与4.7资料发布",
                                "nextWeekPlan", "推进下周合同回款核销"
                        ))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long reportId = objectMapper.readTree(created).path("data").path("id").asLong();

        mockMvc.perform(post("/api/member1/weekly-reports/" + reportId + "/submit")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        // 普通员工不能审阅批注周报(403)，领导审阅成功(200)
        mockMvc.perform(post("/api/member1/weekly-reports/" + reportId + "/review")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leaderComment\":\"越权审阅\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/member1/weekly-reports/" + reportId + "/review")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leaderComment\":\"工作扎实，同意下周计划\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewedBy").value("张国华"));

        // CSV 导出校验
        byte[] csv = mockMvc.perform(get("/api/member1/weekly-reports/export")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, StandardCharsets.UTF_8)).contains("重庆水泵厂有限责任公司员工工作周报汇总表");
    }
}
