package com.cqpb.servmarket.member1.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "01-成员1：基础信息与企业协同（主干契约）")
@RestController
@RequestMapping("/api/member1")
public class Member1TrunkController {

    private final BaseCustomerRepository customerRepository;

    public Member1TrunkController(BaseCustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Operation(summary = "查询客户基础列表（供成员2/3/4下拉联调）")
    @GetMapping("/customers")
    public ApiResponse<List<BaseCustomer>> listCustomers() {
        return ApiResponse.ok(customerRepository.findAll());
    }

    @Operation(summary = "成员1模块接入状态")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "owner", "成员1",
                "chapters", "4.1 基本信息管理、4.7 公司信息发布管理、4.8 日常管理",
                "stage", "TRUNK_READY",
                "customerCount", customerRepository.count()
        ));
    }
}
