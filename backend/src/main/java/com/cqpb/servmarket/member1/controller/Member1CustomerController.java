package com.cqpb.servmarket.member1.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.entity.BaseCustomerContact;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member1.service.Customer360Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "01-成员1：客户档案与360°全景(4.1.1)")
@RestController
@RequestMapping("/api/member1")
public class Member1CustomerController {

    private final BaseCustomerRepository customerRepository;
    private final Customer360Service customer360Service;

    public Member1CustomerController(BaseCustomerRepository customerRepository,
                                     Customer360Service customer360Service) {
        this.customerRepository = customerRepository;
        this.customer360Service = customer360Service;
    }

    @Operation(summary = "查询客户基础列表（兼容成员2/3/4下拉联调契约）")
    @GetMapping("/customers")
    public ApiResponse<List<BaseCustomer>> listCustomers() {
        return ApiResponse.ok(customerRepository.findAll());
    }

    @Operation(summary = "多条件检索客户档案与汇总指标")
    @GetMapping("/customers/search")
    public ApiResponse<Map<String, Object>> searchCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName,
            @RequestParam(defaultValue = "ALL") String industry,
            @RequestParam(defaultValue = "ALL") String creditLevel) {
        return ApiResponse.ok(customer360Service.searchCustomers(keyword, areaName, industry, creditLevel));
    }

    @Operation(summary = "新建客户档案（强制名称唯一性校验）")
    @PostMapping("/customers")
    public ApiResponse<BaseCustomer> createCustomer(@Valid @RequestBody BaseOaDtos.CustomerSaveRequest req) {
        return ApiResponse.ok("客户档案已创建", customer360Service.saveCustomer(null, req));
    }

    @Operation(summary = "编辑客户档案")
    @PutMapping("/customers/{id}")
    public ApiResponse<BaseCustomer> updateCustomer(@PathVariable Long id,
                                                    @Valid @RequestBody BaseOaDtos.CustomerSaveRequest req) {
        return ApiResponse.ok("客户档案已更新", customer360Service.saveCustomer(id, req));
    }

    @Operation(summary = "删除无合同关联的客户档案")
    @DeleteMapping("/customers/{id}")
    public ApiResponse<Void> deleteCustomer(@PathVariable Long id) {
        customer360Service.deleteCustomer(id);
        return ApiResponse.ok("客户档案已删除", null);
    }

    @Operation(summary = "接收成员3合同回款欠款同步回调")
    @PutMapping("/customers/{id}/debt")
    public ApiResponse<BaseCustomer> updateDebt(@PathVariable Long id,
                                                @Valid @RequestBody BaseOaDtos.CustomerDebtUpdateRequest req) {
        return ApiResponse.ok("客户欠款已同步", customer360Service.updateCustomerDebt(id, req.debtAmount()));
    }

    @Operation(summary = "客户360°全景详情（关键人物/商机/合同/应收/服务来访5大视图）")
    @GetMapping("/customers/{id}/aggregate")
    public ApiResponse<Map<String, Object>> aggregate(@PathVariable Long id) {
        return ApiResponse.ok(customer360Service.getCustomerAggregate(id));
    }

    @Operation(summary = "新增客户关键人物")
    @PostMapping("/customers/{id}/contacts")
    public ApiResponse<BaseCustomerContact> addContact(@PathVariable Long id,
                                                       @Valid @RequestBody BaseOaDtos.ContactSaveRequest req) {
        return ApiResponse.ok("关键人物已添加", customer360Service.saveContact(id, null, req));
    }

    @Operation(summary = "修改客户关键人物")
    @PutMapping("/customers/{id}/contacts/{contactId}")
    public ApiResponse<BaseCustomerContact> updateContact(@PathVariable Long id,
                                                          @PathVariable Long contactId,
                                                          @Valid @RequestBody BaseOaDtos.ContactSaveRequest req) {
        return ApiResponse.ok("关键人物已更新", customer360Service.saveContact(id, contactId, req));
    }

    @Operation(summary = "删除客户关键人物")
    @DeleteMapping("/customers/contacts/{contactId}")
    public ApiResponse<Void> deleteContact(@PathVariable Long contactId) {
        customer360Service.deleteContact(contactId);
        return ApiResponse.ok("关键人物已删除", null);
    }

    @Operation(summary = "成员1模块运行状态")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "owner", "成员1",
                "chapters", "4.1 基本信息管理、4.7 公司信息发布、4.8 日常协同与RBAC底座",
                "stage", "FULL_IMPLEMENTED",
                "customerCount", customerRepository.count()
        ));
    }
}
