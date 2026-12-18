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
                        "member", "基础与协同",
                        "code", "BASE",
                        "title", "基础信息与日常协同",
                        "route", "/member1",
                        "status", "运行正常",
                        "metricLabel", "客户档案 / 在册账号",
                        "metricValue", customerRepository.count() + " / " + userRepository.count()
                ),
                Map.of(
                        "member", "售前营销",
                        "code", "SALES",
                        "title", "售前营销与价格报价",
                        "route", "/member2",
                        "status", "运行正常",
                        "metricLabel", "在途销售机会",
                        "metricValue", String.valueOf(oppRepository.count())
                ),
                Map.of(
                        "member", "合同与财务",
                        "code", "CONTRACT",
                        "title", "合同履约与应收管理",
                        "route", "/member3/contracts",
                        "status", "运行正常",
                        "metricLabel", "销售合同 / 应收计划",
                        "metricValue", contractRepository.count() + " / " + arPlanRepository.count()
                ),
                Map.of(
                        "member", "售后服务",
                        "code", "SERVICE",
                        "title", "售后4S与设备运维",
                        "route", "/member4",
                        "status", "运行正常",
                        "metricLabel", "4S服务与远程监控",
                        "metricValue", "在线受控"
                )
        );
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("systemName", "重庆水泵厂营销及服务一体化管理系统");
        result.put("overdueArCount", arPlanRepository.countByArStatus("OVERDUE"));
        result.put("domains", domains);
        return ApiResponse.ok(result);
    }
}
