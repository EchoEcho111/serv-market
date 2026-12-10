package com.cqpb.servmarket.system;

import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "00-系统工作台与健康探测")
@RestController
@RequestMapping("/api/system")
public class SystemOverviewController {

    private final SysUserRepository userRepository;
    private final BaseCustomerRepository customerRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;

    public SystemOverviewController(SysUserRepository userRepository,
                                    BaseCustomerRepository customerRepository,
                                    SalesOpportunityStubRepository oppRepository,
                                    ContractRepository contractRepository,
                                    ArPlanRepository arPlanRepository) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.oppRepository = oppRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
    }

    @Operation(summary = "健康检查")
    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "status", "UP",
                "service", "serv-market-backend",
                "stack", "Spring Boot 3.5.8 + Spring Data JPA",
                "serverTime", LocalDateTime.now().toString()
        ));
    }

    @Operation(summary = "全链路四人分工工作台总览")
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        List<Map<String, Object>> domains = List.of(
                Map.of(
                        "member", "成员1",
                        "code", "4.1 / 4.7 / 4.8",
                        "title", "基础信息与企业协同管理",
                        "route", "/member1",
                        "status", "主干契约就绪",
                        "metricLabel", "客户档案 / 系统账号",
                        "metricValue", customerRepository.count() + " / " + userRepository.count()
                ),
                Map.of(
                        "member", "成员2",
                        "code", "4.2 / 4.4",
                        "title", "售前营销与价格报价管理",
                        "route", "/member2",
                        "status", "主干契约就绪",
                        "metricLabel", "在途销售机会",
                        "metricValue", String.valueOf(oppRepository.count())
                ),
                Map.of(
                        "member", "成员3",
                        "code", "4.3 / 4.5 / BI",
                        "title", "合同履约、应收账款与决策分析",
                        "route", "/member3/contracts",
                        "status", "核心JPA骨架已联调",
                        "metricLabel", "销售合同 / 应收计划",
                        "metricValue", contractRepository.count() + " / " + arPlanRepository.count()
                ),
                Map.of(
                        "member", "成员4",
                        "code", "4.6",
                        "title", "售后服务与设备运维监控",
                        "route", "/member4",
                        "status", "主干契约就绪",
                        "metricLabel", "服务工单 / 4S设备",
                        "metricValue", "待成员4接入"
                )
        );
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("systemName", "重庆水泵厂营销及服务一体化管理系统");
        result.put("overdueArCount", arPlanRepository.countByArStatus("OVERDUE"));
        result.put("domains", domains);
        return ApiResponse.ok(result);
    }
}
