package com.cqpb.servmarket.member3.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.member3.service.BiAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "03-成员3：经营决策分析(BI)")
@RestController
@RequestMapping("/api/member3/bi")
public class BiController {

    private final BiAnalyticsService biAnalyticsService;

    public BiController(BiAnalyticsService biAnalyticsService) {
        this.biAnalyticsService = biAnalyticsService;
    }

    @Operation(summary = "获取全维度BI经营决策分析数据（支持按片区与部门筛选）")
    @GetMapping("/full")
    public ApiResponse<Map<String, Object>> full(
            @RequestParam(required = false) String areaName,
            @RequestParam(required = false) String handlerDept) {
        return ApiResponse.ok(biAnalyticsService.buildFullAnalytics(areaName, deptOrNull(handlerDept)));
    }

    @Operation(summary = "兼容概览接口")
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        Map<String, Object> full = biAnalyticsService.buildFullAnalytics(null, null);
        return ApiResponse.ok(full);
    }

    private String deptOrNull(String v) {
        return (v == null || v.isBlank() || "ALL".equalsIgnoreCase(v)) ? null : v;
    }
}
