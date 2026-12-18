package com.cqpb.servmarket;

import com.cqpb.servmarket.member4.entity.IotMeterPoint;
import com.cqpb.servmarket.member4.repository.IotAlarmLogRepository;
import com.cqpb.servmarket.member4.repository.IotMeterPointRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Member4BusinessTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IotMeterPointRepository meterPointRepository;

    @Autowired
    private IotAlarmLogRepository alarmLogRepository;

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", "123456"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    @Test
    void seededMember4EndpointsWorkWithoutOpenInView() throws Exception {
        String token = login("dept_mgr");

        mockMvc.perform(get("/api/member4/orders").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/api/member4/pump-detail")
                        .header("Authorization", "Bearer " + token)
                        .param("contractNo", "CQPB-2026-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.equipments.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/member4/equipments").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));

        mockMvc.perform(get("/api/member4/iot/realtime").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.points.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(11)))
                .andExpect(jsonPath("$.data.spaceNodes.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/api/member4/iot/curves")
                        .header("Authorization", "Bearer " + token)
                        .param("pointCodes", "FLOW_CW01,V_HEAD_CW01")
                        .param("granularity", "HOUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.series.length()").value(2));
    }

    @Test
    @Transactional
    void warrantyAuditGateAndFull7StateOrderCloseFlow() throws Exception {
        String clerkToken = login("sales_clerk");
        String leadToken = login("exec_lead");
        String areaMgrToken = login("area_mgr");

        // M4-UT-01：新建“无偿三包”工单必须先审批，未审批拦截直接派单
        String warrantyJson = mockMvc.perform(post("/api/member4/orders")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "serviceType", "WARRANTY",
                                "contractNo", "CQPB-2026-001",
                                "requestDesc", "质保期内机械密封渗漏测试三包流转"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AUDITING"))
                .andExpect(jsonPath("$.data.auditStatus").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long orderId = objectMapper.readTree(warrantyJson).path("data").path("id").asLong();

        // 未通过审批尝试派单 → 拦截400
        mockMvc.perform(post("/api/member4/orders/" + orderId + "/assign")
                        .header("Authorization", "Bearer " + areaMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeUsername\":\"dept_mgr\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("禁止直接派单")));

        // 领导审批通过 → 派单 → 录入外供件跟踪 → 完工选设备 → 领导派回访 → 销售评价自动闭单（M4-UT-02）
        mockMvc.perform(post("/api/member4/orders/" + orderId + "/audit")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"opinion\":\"同意无偿三包\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value("APPROVED"));

        mockMvc.perform(post("/api/member4/orders/" + orderId + "/assign")
                        .header("Authorization", "Bearer " + areaMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeUsername\":\"dept_mgr\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        mockMvc.perform(post("/api/member4/orders/" + orderId + "/tracks")
                        .header("Authorization", "Bearer " + areaMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "faultReason", "外供机封弹簧疲劳",
                                "solution", "现场更换集装式机封并试车达标",
                                "replacedParts", "MF-140A机封×1",
                                "externalPart", true,
                                "externalVendor", "丹东克隆密封",
                                "externalModel", "KL-MF140A"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));

        mockMvc.perform(post("/api/member4/orders/" + orderId + "/complete")
                        .header("Authorization", "Bearer " + areaMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipmentNo\":\"EQ-CW-001\",\"finalNote\":\"72小时无渗漏\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE_WAIT_CONFIRM"));

        mockMvc.perform(post("/api/member4/orders/" + orderId + "/assign-eval")
                        .header("Authorization", "Bearer " + areaMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evaluatorUsername\":\"sales_clerk\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EVALUATING"));

        mockMvc.perform(post("/api/member4/orders/" + orderId + "/evaluate")
                        .header("Authorization", "Bearer " + clerkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evalScore\":5,\"evalLevel\":\"非常满意\",\"evalRemark\":\"客户非常认可\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    @Transactional
    void maintPlanCategoryGuardAndIotVirtualFormulaAlarmDiagnosis() throws Exception {
        String token = login("exec_lead");

        // M4-UT-03：同一设备大类限制仅能建1套大类维保计划
        mockMvc.perform(post("/api/member4/maint-plans")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "planScope", "CATEGORY",
                                "productCategory", "高压锅炉给水泵",
                                "maintCycleDays", 90,
                                "maintItems", "重复大类测试",
                                "nextDueDate", LocalDate.now().plusDays(30).toString()
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("仅允许建1套")));

        // 到期扫描命中预置逾期/临期计划
        mockMvc.perform(post("/api/member4/maint-plans/scan").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alertCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        // M4-UT-04：修改虚拟表计公式实时生效 + 手工注入超限温度触发报警 + 专家诊断降分
        IotMeterPoint virtualHead = meterPointRepository.findByPointCode("V_HEAD_CW01").orElseThrow();
        mockMvc.perform(put("/api/member4/iot/points/" + virtualHead.getId() + "/formula")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formulaExpr\":\"(POUT_CW01 - PIN_CW01) * 100\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latestValue").value(586.0));

        long alarmsBefore = alarmLogRepository.count();
        mockMvc.perform(post("/api/member4/iot/telemetry/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pointCode\":\"TEMP_CW01\",\"rawValue\":88.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alarmTriggered").value(true));
        assertThat(alarmLogRepository.count()).isGreaterThan(alarmsBefore);

        mockMvc.perform(get("/api/member4/iot/diagnose")
                        .header("Authorization", "Bearer " + token)
                        .param("equipmentNo", "EQ-CW-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.healthScore").value(org.hamcrest.Matchers.lessThan(85)));
    }
}
