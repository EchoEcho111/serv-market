package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "02-成员2：售前营销与价格报价（主干契约）")
@RestController
@RequestMapping("/api/member2")
public class Member2TrunkController {

    private final SalesOpportunityStubRepository oppRepository;

    public Member2TrunkController(SalesOpportunityStubRepository oppRepository) {
        this.oppRepository = oppRepository;
    }

    @Operation(summary = "查询可供合同关联的未关闭销售机会（供成员3联调）")
    @GetMapping("/opportunities/available")
    public ApiResponse<List<SalesOpportunityStub>> listAvailableOpportunities() {
        return ApiResponse.ok(oppRepository.findByStatusNot("CLOSED"));
    }

    @Operation(summary = "成员2模块接入状态")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "owner", "成员2",
                "chapters", "4.2 销售管理、4.4 价格本管理",
                "stage", "TRUNK_READY",
                "opportunityCount", oppRepository.count()
        ));
    }
}
