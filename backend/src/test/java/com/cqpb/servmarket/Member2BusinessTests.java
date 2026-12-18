package com.cqpb.servmarket;

import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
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
class Member2BusinessTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SalesOpportunityStubRepository oppRepository;

    @Autowired
    private StagnantItemStubRepository stagnantRepository;

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    @Test
    void seededMember2ReadEndpointsWorkWithoutOpenInView() throws Exception {
        String clerkToken = login("sales_clerk");

        // 校验 Member2DataInitializer 在 DataInitializer 之后完整初始化
        mockMvc.perform(get("/api/member2/visits").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));

        String oppListJson = mockMvc.perform(get("/api/member2/opportunities").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(8)))
                .andReturn().getResponse().getContentAsString();
        long firstOppId = objectMapper.readTree(oppListJson).path("data").path("records").get(0).path("id").asLong();

        mockMvc.perform(get("/api/member2/opportunities/" + firstOppId).header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sharedAreas").isArray())
                .andExpect(jsonPath("$.data.tracks").isArray());

        mockMvc.perform(get("/api/member2/price-book").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(10)));

        String quotesJson = mockMvc.perform(get("/api/member2/quotes").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data[0].items.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data[0].competitors.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andReturn().getResponse().getContentAsString();
        long quoteId = objectMapper.readTree(quotesJson).path("data").get(0).path("id").asLong();

        mockMvc.perform(get("/api/member2/quotes/" + quoteId).header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());

        mockMvc.perform(get("/api/member2/inventory/stock").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(7)));

        mockMvc.perform(get("/api/member2/stagnant/search").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));

        mockMvc.perform(get("/api/member2/bids").header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    @Test
    @Transactional
    void opportunitySubmitLockShareAssignAndTrackFlow() throws Exception {
        String clerkToken = login("sales_clerk");
        String mgrToken = login("area_mgr");

        // 1. 新建临时客户草稿机会
        String created = mockMvc.perform(post("/api/member2/opportunities")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "oppName", "测试模糊客户高压泵商机",
                                "projectName", "西部化工测试项目",
                                "tempCustomer", true,
                                "customerName", "待工商核名客户(临时)",
                                "areaName", "西南片区",
                                "budgetAmount", 1500000
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.tempCustomer").value(true))
                .andReturn().getResponse().getContentAsString();

        long oppId = objectMapper.readTree(created).path("data").path("id").asLong();

        // 2. 提交锁定后禁止修改与删除（4.2.2.1）
        mockMvc.perform(post("/api/member2/opportunities/" + oppId + "/submit")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        mockMvc.perform(delete("/api/member2/opportunities/" + oppId)
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不可删除")));

        // 3. 跨片区多选传递 + 多员工分配 + 跟踪录入（4.2.2.2 / 4.2.2.3）
        mockMvc.perform(post("/api/member2/opportunities/" + oppId + "/share-areas")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("areaNames", List.of("华东片区", "华南片区")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sharedAreas.length()").value(3));

        mockMvc.perform(post("/api/member2/opportunities/" + oppId + "/assign")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("usernames", List.of("sales_clerk", "area_mgr2")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assignees.length()").value(2));

        mockMvc.perform(post("/api/member2/opportunities/" + oppId + "/tracks")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matter", "现场参数核对",
                                "visitTime", LocalDate.now().toString(),
                                "detailDesc", "确认流量160m³/h、扬程500m"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tracks.length()").value(1));
    }

    @Test
    @Transactional
    void stagnant7ParamMatchLockAndBidSummaryLinkage() throws Exception {
        String clerkToken = login("sales_clerk");
        String leadToken = login("exec_lead");

        // 1. 7参数检索命中呆滞泵
        mockMvc.perform(get("/api/member2/stagnant/search")
                        .header("Authorization", "Bearer " + clerkToken)
                        .param("minCaliber", "150")
                        .param("minFlow", "150")
                        .param("filterMaterial", "316L"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        StagnantItemStub avail = stagnantRepository.findByStatus("AVAILABLE").get(0);

        // 非领导角色调价被拦截(403)，公司领导调价成功(200)
        mockMvc.perform(put("/api/member2/stagnant/" + avail.getId() + "/price")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stagnantPrice\":450000}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/member2/stagnant/" + avail.getId() + "/price")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stagnantPrice\":450000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stagnantPrice").value(450000.0));

        // 首次降库锁定成功，重复降库被乐观锁/状态机拦截
        mockMvc.perform(post("/api/member2/stagnant/" + avail.getId() + "/reduce")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LOCKED"));

        mockMvc.perform(post("/api/member2/stagnant/" + avail.getId() + "/reduce")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("无法重复降库")));

        // 2. 分部门报价单生成与导出CSV（4.4 + 4.2.4）
        String quoteResp = mockMvc.perform(post("/api/member2/quotes")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerName", "中国石化重庆川维化工有限公司",
                                "projectName", "自动化报价验证项目",
                                "quoteName", "测试含税报价单",
                                "deptCode", "销售处",
                                "taxRate", 13,
                                "items", List.of(Map.of(
                                        "productCode", "SB-DG155",
                                        "productName", "高压锅炉给水泵",
                                        "productModel", "DG155-67x9",
                                        "quantity", 2,
                                        "unitPrice", 680000,
                                        "stagnant", false
                                )),
                                "competitors", List.of(Map.of("competitorName", "某竞品厂", "competitorPrice", 1600000))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subtotalAmount").value(1360000.0))
                .andExpect(jsonPath("$.data.totalAmount").value(1536800.0))
                .andReturn().getResponse().getContentAsString();
        long quoteId = objectMapper.readTree(quoteResp).path("data").path("id").asLong();

        byte[] csv = mockMvc.perform(get("/api/member2/quotes/" + quoteId + "/export")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, StandardCharsets.UTF_8)).contains("重庆水泵厂有限责任公司销售报价单");

        // 3. 投标审批与总结自动联动销售机会状态（4.2.6）
        SalesOpportunityStub opp = oppRepository.findByStatusNot("CLOSED").get(0);
        String bidJson = mockMvc.perform(post("/api/member2/bids")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bidName", "联动测试公开招标",
                                "bidType", "公开招标",
                                "oppId", opp.getId(),
                                "oppNo", opp.getOppNo(),
                                "customerName", opp.getCustomerName(),
                                "projectName", opp.getProjectName(),
                                "bidPrice", 1500000
                        ))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long bidId = objectMapper.readTree(bidJson).path("data").path("id").asLong();

        mockMvc.perform(post("/api/member2/bids/" + bidId + "/submit")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/member2/bids/" + bidId + "/approve")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"同意投标\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));

        // 流标 → 机会保留
        mockMvc.perform(post("/api/member2/bids/" + bidId + "/summary")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bidResult\":\"FAILED\",\"summaryText\":\"招标方延期流标\"}"))
                .andExpect(status().isOk());
        assertThat(oppRepository.findById(opp.getId()).orElseThrow().getStatus()).isEqualTo("TRACKING");

        // 未中标 → 销售机会自动修改为已关闭(CLOSED)
        mockMvc.perform(post("/api/member2/bids/" + bidId + "/summary")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bidResult\":\"LOST\",\"summaryText\":\"价格略高于最低价未中标\"}"))
                .andExpect(status().isOk());
        assertThat(oppRepository.findById(opp.getId()).orElseThrow().getStatus()).isEqualTo("CLOSED");
    }
}
