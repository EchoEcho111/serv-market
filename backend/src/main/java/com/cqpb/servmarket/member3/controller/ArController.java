package com.cqpb.servmarket.member3.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member3.dto.ArDtos;
import com.cqpb.servmarket.member3.entity.ArReceipt;
import com.cqpb.servmarket.member3.entity.ArRemindLog;
import com.cqpb.servmarket.member3.service.ArService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Tag(name = "03-成员3：应收账计划、FIFO核销与逾期提醒")
@RestController
@RequestMapping("/api/member3/ar")
public class ArController {

    private final ArService arService;
    private final SysUserRepository userRepository;

    public ArController(ArService arService, SysUserRepository userRepository) {
        this.arService = arService;
        this.userRepository = userRepository;
    }

    @Operation(summary = "多维度查询应收账计划与合同实绩偏差对比")
    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard(
            @RequestParam(defaultValue = "ALL") String dimension,
            @RequestParam(required = false) String dimensionValue,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(arService.queryDashboard(dimension, dimensionValue, status, keyword));
    }

    @Operation(summary = "授权修改应收账计划应付时间（4.5.1）")
    @PutMapping("/plans/{id}/due-date")
    public ApiResponse<Map<String, Object>> updateDueDate(@PathVariable Long id,
                                                          @Valid @RequestBody ArDtos.DueDateUpdateRequest req,
                                                          Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("应付时间已更新", arService.updateDueDate(id, req, u.getRealName(), u.getRoleCode()));
    }

    @Operation(summary = "FIFO自动消账预览模拟（提交前实时演算各阶段核销明细）")
    @GetMapping("/receipts/preview")
    public ApiResponse<Map<String, Object>> previewFifo(@RequestParam Long contractId,
                                                        @RequestParam BigDecimal amount) {
        return ApiResponse.ok(arService.previewFifoAllocation(contractId, amount));
    }

    @Operation(summary = "录入到款并按应付款时间顺序自动消账（4.5.2）")
    @PostMapping("/receipts")
    public ApiResponse<Map<String, Object>> recordReceipt(@Valid @RequestBody ArDtos.ReceiptCreateRequest req,
                                                          Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("到款已入账并完成FIFO自动消账", arService.recordReceipt(req, u.getRealName()));
    }

    @Operation(summary = "查询到款核销流水台账")
    @GetMapping("/receipts")
    public ApiResponse<List<ArReceipt>> listReceipts(@RequestParam(required = false) Long contractId) {
        return ApiResponse.ok(arService.listReceipts(contractId));
    }

    @Operation(summary = "手动触发一次到期/逾期扫描提醒（供演示验证）")
    @PostMapping("/scan-overdue")
    public ApiResponse<Map<String, Object>> scanOverdue() {
        return ApiResponse.ok("逾期与临期扫描已完成", arService.scanOverdueAndDueSoon());
    }

    @Operation(summary = "查询到期/逾期催款提醒列表（4.5.3）")
    @GetMapping("/reminds")
    public ApiResponse<List<ArRemindLog>> listReminds() {
        return ApiResponse.ok(arService.listReminds());
    }

    @Operation(summary = "确认催款提醒并登记跟进备注")
    @PostMapping("/reminds/{id}/ack")
    public ApiResponse<ArRemindLog> ackRemind(@PathVariable Long id,
                                              @RequestBody(required = false) ArDtos.RemindAckRequest req,
                                              Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("已标记催款跟进", arService.acknowledgeRemind(id, req, u.getRealName()));
    }

    @Operation(summary = "导出多维应收账统计报表（UTF-8 CSV，Excel直接打开）")
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "ALL") String dimension,
            @RequestParam(required = false) String dimensionValue,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) String keyword) {
        byte[] bytes = arService.exportArCsv(dimension, dimensionValue, status, keyword);
        String fname = URLEncoder.encode("重泵应收账计划与实绩对比表.csv", StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fname)
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户信息"));
    }
}
