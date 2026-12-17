package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "02-成员2：售前营销与价格报价（主干契约）")
@RestController
@RequestMapping("/api/member2")
public class Member2TrunkController {

    private final SalesOpportunityStubRepository oppRepository;
    private final StagnantItemStubRepository stagnantRepository;

    public Member2TrunkController(SalesOpportunityStubRepository oppRepository,
                                  StagnantItemStubRepository stagnantRepository) {
        this.oppRepository = oppRepository;
        this.stagnantRepository = stagnantRepository;
    }

    @Operation(summary = "查询可供合同关联的未关闭销售机会（供成员3联调）")
    @GetMapping("/opportunities/available")
    public ApiResponse<List<SalesOpportunityStub>> listAvailableOpportunities() {
        return ApiResponse.ok(oppRepository.findByStatusNot("CLOSED"));
    }

    @Operation(summary = "关闭销售机会（合同生效后回调）")
    @PostMapping("/opportunities/{id}/close")
    public ApiResponse<SalesOpportunityStub> closeOpportunity(@PathVariable Long id) {
        SalesOpportunityStub opp = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        opp.setStatus("CLOSED");
        return ApiResponse.ok(oppRepository.save(opp));
    }

    @Operation(summary = "查询已降库锁定的呆滞产品（供成员3合同明细选择）")
    @GetMapping("/stagnant/locked")
    public ApiResponse<List<StagnantItemStub>> listLockedStagnantItems() {
        return ApiResponse.ok(stagnantRepository.findByStatus("LOCKED"));
    }

    @Operation(summary = "成员2模块接入状态")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "owner", "成员2",
                "chapters", "4.2 销售管理、4.4 价格本管理",
                "stage", "TRUNK_READY",
                "opportunityCount", oppRepository.count(),
                "lockedStagnantCount", stagnantRepository.findByStatus("LOCKED").size()
        ));
    }
}
