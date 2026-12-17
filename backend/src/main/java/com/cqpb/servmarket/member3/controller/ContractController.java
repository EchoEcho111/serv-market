package com.cqpb.servmarket.member3.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member3.dto.ContractDtos;
import com.cqpb.servmarket.member3.service.ContractService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "03-成员3：合同履约与四级动态审批")
@RestController
@RequestMapping("/api/member3/contracts")
public class ContractController {

    private final ContractService contractService;
    private final SysUserRepository userRepository;

    public ContractController(ContractService contractService, SysUserRepository userRepository) {
        this.contractService = contractService;
        this.userRepository = userRepository;
    }

    @Operation(summary = "多条件查询合同列表与待办统计")
    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String approvalStatus,
            @RequestParam(required = false) String areaName,
            @RequestParam(required = false) String handlerDept,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "false") boolean onlyMyPending,
            Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok(contractService.searchContracts(
                keyword, approvalStatus, areaName, handlerDept, customerId, onlyMyPending, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "查询合同完整详情（三页签、四级审批轨、执行日志、应收与核销）")
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id, Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok(contractService.getContractDetail(id, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "新建合同（同步生成付款阶段应收计划与降库锁定消费）")
    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody ContractDtos.ContractSaveRequest req, Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("合同创建成功", contractService.createContract(req, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "编辑合同（仅草稿或驳回态可修改）")
    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id,
                                                   @Valid @RequestBody ContractDtos.ContractSaveRequest req,
                                                   Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("合同修改成功", contractService.updateContract(id, req, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "删除草稿或驳回合同")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        contractService.deleteContract(id);
        return ApiResponse.ok("合同已删除", null);
    }

    @Operation(summary = "提交合同并动态配置四级审批节点审核人")
    @PostMapping("/{id}/submit-approval")
    public ApiResponse<Map<String, Object>> submitApproval(@PathVariable Long id,
                                                           @Valid @RequestBody ContractDtos.SubmitApprovalRequest req,
                                                           Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("已提交四级审批流", contractService.submitForApproval(id, req, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "执行当前层级审批（同意推进会签或驳回重提）")
    @PostMapping("/{id}/approve")
    public ApiResponse<Map<String, Object>> approve(@PathVariable Long id,
                                                    @Valid @RequestBody ContractDtos.ApprovalActionRequest req,
                                                    Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("审批操作已生效", contractService.processApproval(id, req, u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "更新合同生产执行动态并写入里程碑日志")
    @PutMapping("/{id}/exec-progress")
    public ApiResponse<Map<String, Object>> updateProgress(@PathVariable Long id,
                                                           @Valid @RequestBody ContractDtos.ExecProgressUpdateRequest req,
                                                           Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("执行动态已更新", contractService.updateExecProgress(id, req, u.getRealName()));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户信息"));
    }
}
