package com.cqpb.servmarket;

import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Member3BusinessTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BaseCustomerRepository customerRepository;

    @Autowired
    private SalesOpportunityStubRepository oppRepository;

    @Autowired
    private StagnantItemStubRepository stagnantRepository;

    @Autowired
    private ArPlanRepository arPlanRepository;

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    @Test
    void contractValidationAndEndToEndApprovalAndFifoSettlement() throws Exception {
        String clerkToken = login("sales_clerk");
        BaseCustomer customer = customerRepository.findAll().get(0);
        BigDecimal debtBefore = customer.getDebtAmount();
        SalesOpportunityStub opp = oppRepository.findByStatusNot("CLOSED").get(0);
        StagnantItemStub stagnant = stagnantRepository.findByStatus("LOCKED").get(0);

        // 1. 校验拦截：业绩占比之和不为100%应返回400
        Map<String, Object> badRatioReq = buildContractPayload(
                "CQPB-TEST-BAD-1", customer, opp, stagnant,
                List.of(Map.of("leaderName", "李明远", "areaName", "西南片区", "ratioPercent", 80)),
                List.of(Map.of("stageNo", 1, "stageName", "全款", "dueAmount", 1000000, "dueDate", LocalDate.now().plusDays(10).toString(), "ownerName", "刘晓梅"))
        );
        mockMvc.perform(post("/api/member3/contracts")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRatioReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("100%")));

        // 2. 校验拦截：付款阶段之和不等于合同总价应返回400
        Map<String, Object> badStageReq = buildContractPayload(
                "CQPB-TEST-BAD-2", customer, opp, stagnant,
                List.of(Map.of("leaderName", "李明远", "areaName", "西南片区", "ratioPercent", 100)),
                List.of(Map.of("stageNo", 1, "stageName", "首付", "dueAmount", 500000, "dueDate", LocalDate.now().plusDays(10).toString(), "ownerName", "刘晓梅"))
        );
        mockMvc.perform(post("/api/member3/contracts")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badStageReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("必须等于合同总价")));

        // 3. 合法创建合同（含降库品 + 3期付款阶段：30万/40万/30万）
        Map<String, Object> validReq = buildContractPayload(
                "CQPB-TEST-001", customer, opp, stagnant,
                List.of(
                        Map.of("leaderName", "李明远", "areaName", "西南片区", "ratioPercent", 60),
                        Map.of("leaderName", "刘晓梅", "areaName", "西南片区", "ratioPercent", 40)
                ),
                List.of(
                        Map.of("stageNo", 1, "stageName", "预付款(30%)", "dueAmount", 300000, "dueDate", LocalDate.now().minusDays(3).toString(), "ownerName", "刘晓梅"),
                        Map.of("stageNo", 2, "stageName", "发货款(40%)", "dueAmount", 400000, "dueDate", LocalDate.now().plusDays(30).toString(), "ownerName", "刘晓梅"),
                        Map.of("stageNo", 3, "stageName", "质保金(30%)", "dueAmount", 300000, "dueDate", LocalDate.now().plusDays(180).toString(), "ownerName", "刘晓梅")
                )
        );
        String createdJson = mockMvc.perform(post("/api/member3/contracts")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.arPlans.length()").value(3))
                .andReturn().getResponse().getContentAsString();

        long contractId = objectMapper.readTree(createdJson).path("data").path("id").asLong();
        // 联调断言：所选呆滞品已由LOCKED转为USED
        assertThat(stagnantRepository.findById(stagnant.getId()).orElseThrow().getStatus()).isEqualTo("USED");

        // 4. 提交四级审批（第1级配置2名片区负责人会签：area_mgr + area_mgr2）
        Map<String, Object> submitReq = Map.of("nodes", List.of(
                Map.of("levelOrder", 1, "approverUsername", "area_mgr"),
                Map.of("levelOrder", 1, "approverUsername", "area_mgr2"),
                Map.of("levelOrder", 2, "approverUsername", "dept_mgr"),
                Map.of("levelOrder", 3, "approverUsername", "exec_lead"),
                Map.of("levelOrder", 4, "approverUsername", "cfo")
        ));
        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/submit-approval")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.currentLevel").value(1));

        // 5. 第1级会签：仅area_mgr同意时仍停留在第1级
        String area1Token = login("area_mgr");
        String area2Token = login("area_mgr2");
        String deptToken = login("dept_mgr");
        String execToken = login("exec_lead");
        String cfoToken = login("cfo");

        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/approve")
                        .header("Authorization", "Bearer " + area1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"片区1同意\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentLevel").value(1));

        // 第2名会签人area_mgr2同意后自动推进至第2级
        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/approve")
                        .header("Authorization", "Bearer " + area2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"片区2会签同意\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentLevel").value(2));

        // 依次完成第2/3/4级审批直至生效
        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/approve")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"部门通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentLevel").value(3));

        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/approve")
                        .header("Authorization", "Bearer " + execToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"公司领导同意\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentLevel").value(4));

        mockMvc.perform(post("/api/member3/contracts/" + contractId + "/approve")
                        .header("Authorization", "Bearer " + cfoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"财务终审通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data.currentLevel").value(5));

        // 跨成员联调断言：合同终审通过后成员2原销售机会自动关闭！
        assertThat(oppRepository.findById(opp.getId()).orElseThrow().getStatus()).isEqualTo("CLOSED");

        // 6. 更新4.3.2生产执行进度并验证加权百分比与日志留痕
        mockMvc.perform(put("/api/member3/contracts/" + contractId + "/exec-progress")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "designStatus", "已完成",
                                "purchaseStatus", "已完成",
                                "productionStatus", "进行中",
                                "manufactureStatus", "未开始",
                                "assemblyStatus", "未开始",
                                "shipStatus", "未发货",
                                "milestoneNote", "图纸与铸件采购已完成"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.execProgress.overallPercent").value(50))
                .andExpect(jsonPath("$.data.execLogs.length()").value(1));

        // 7. 验证4.5.2 FIFO自动消账算法：录入一笔50万元到款，自动冲销第1期30万(结清)+第2期20万(部分核销)
        mockMvc.perform(post("/api/member3/ar/receipts")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "contractId", contractId,
                                "receiveDate", LocalDate.now().toString(),
                                "receiveAmount", 500000,
                                "paymentMethod", "银行电汇",
                                "remark", "首笔电汇到账"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contractPaidAmount").value(500000.0))
                .andExpect(jsonPath("$.data.contractUnpaidAmount").value(500000.0));

        List<ArPlan> afterPlans = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(contractId);
        assertThat(afterPlans.get(0).getArStatus()).isEqualTo("PAID");
        assertThat(afterPlans.get(0).getPaidAmount()).isEqualByComparingTo("300000.00");
        assertThat(afterPlans.get(1).getArStatus()).isEqualTo("PARTIAL");
        assertThat(afterPlans.get(1).getPaidAmount()).isEqualByComparingTo("200000.00");
        assertThat(afterPlans.get(2).getArStatus()).isEqualTo("UNPAID");

        // 超额核销拦截测试：当前仅余50万，录入60万应报错
        mockMvc.perform(post("/api/member3/ar/receipts")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "contractId", contractId,
                                "receiveDate", LocalDate.now().toString(),
                                "receiveAmount", 600000,
                                "paymentMethod", "银行电汇",
                                "remark", "超额测试"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("超过合同剩余未收金额")));

        // 跨成员客户欠款同步验证（原欠款 + 新增合同100万 - 到款50万 = 原欠款 + 50万）
        BigDecimal debtAfter = customerRepository.findById(customer.getId()).orElseThrow().getDebtAmount();
        assertThat(debtAfter).isEqualByComparingTo(debtBefore.add(new BigDecimal("500000.00")));

        // 8. 导出CSV报表接口断言（UTF-8 BOM与中文表头）
        byte[] csv = mockMvc.perform(get("/api/member3/ar/export")
                        .header("Authorization", "Bearer " + clerkToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, java.nio.charset.StandardCharsets.UTF_8)).contains("应收账编号,合同号");
    }

    @Test
    void dueDateAuthorizationAndOverdueReminderFlow() throws Exception {
        String cfoToken = login("cfo");
        String areaToken = login("area_mgr");
        ArPlan unpaid = arPlanRepository.findAll().stream()
                .filter(p -> !"PAID".equals(p.getArStatus()))
                .findFirst().orElseThrow();

        // 片区负责人无权直接修改应收账应付时间 → 403
        mockMvc.perform(put("/api/member3/ar/plans/" + unpaid.getId() + "/due-date")
                        .header("Authorization", "Bearer " + areaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dueDate", LocalDate.now().minusDays(5).toString(),
                                "ownerName", "李明远",
                                "reason", "越权测试"
                        ))))
                .andExpect(status().isForbidden());

        // 财务总监有权调整应付时间至过去日期 → 自动转为OVERDUE
        mockMvc.perform(put("/api/member3/ar/plans/" + unpaid.getId() + "/due-date")
                        .header("Authorization", "Bearer " + cfoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dueDate", LocalDate.now().minusDays(5).toString(),
                                "ownerName", "刘晓梅",
                                "reason", "按补充协议提前收款节点"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.arStatus").value("OVERDUE"));

        // 触发扫描并确认提醒
        mockMvc.perform(post("/api/member3/ar/scan-overdue")
                        .header("Authorization", "Bearer " + cfoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadRemindCount").isNumber());

        String remindsJson = mockMvc.perform(get("/api/member3/ar/reminds")
                        .header("Authorization", "Bearer " + cfoToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode firstRemind = objectMapper.readTree(remindsJson).path("data").get(0);
        assertThat(firstRemind).isNotNull();
    }

    private Map<String, Object> buildContractPayload(String no, BaseCustomer cust, SalesOpportunityStub opp,
                                                     StagnantItemStub stagnant,
                                                     List<Map<String, Object>> ratios,
                                                     List<Map<String, Object>> stages) {
        return Map.ofEntries(
                Map.entry("contractNo", no),
                Map.entry("projectName", "自动化测试泵组项目"),
                Map.entry("oppId", opp.getId()),
                Map.entry("oppNo", opp.getOppNo()),
                Map.entry("customerId", cust.getId()),
                Map.entry("customerName", cust.getCustomerName()),
                Map.entry("areaName", cust.getAreaName()),
                Map.entry("handlerDept", "销售处"),
                Map.entry("handlerName", "刘晓梅"),
                Map.entry("totalAmount", 1000000),
                Map.entry("signDate", LocalDate.now().toString()),
                Map.entry("deliveryDate", LocalDate.now().plusDays(90).toString()),
                Map.entry("items", List.of(
                        Map.of(
                                "itemType", "降库产品",
                                "productModel", stagnant.getModel(),
                                "productCategory", stagnant.getProductCategory(),
                                "productName", stagnant.getName(),
                                "quantity", 1,
                                "unitPrice", 1000000,
                                "stagnant", true,
                                "stagnantItemId", stagnant.getId()
                        )
                )),
                Map.entry("perfRatios", ratios),
                Map.entry("paymentStages", stages)
        );
    }
}
