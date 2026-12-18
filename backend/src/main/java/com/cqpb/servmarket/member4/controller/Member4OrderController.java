package com.cqpb.servmarket.member4.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.AsReturnPump;
import com.cqpb.servmarket.member4.service.AfterSalesOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "04-成员4：售后工单7态闭环、返厂维修与零件降库(4.6.1~4.6.6)")
@RestController
@RequestMapping("/api/member4")
public class Member4OrderController {

    private final AfterSalesOrderService orderService;
    private final SysUserRepository userRepository;

    public Member4OrderController(AfterSalesOrderService orderService, SysUserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    @Operation(summary = "成员4模块运行状态与售后统计（供成员3 BI与工作台调用）")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        Map<String, Object> stats = orderService.getAfterSalesStats();
        return ApiResponse.ok(Map.of(
                "owner", "成员4",
                "chapters", "4.6 售后服务、4S主动维保与远程设备状态监控",
                "stage", "FULL_IMPLEMENTED",
                "stats", stats
        ));
    }

    @Operation(summary = "售后统计指标接口（供成员3 BI看板联调）")
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(orderService.getAfterSalesStats());
    }

    @Operation(summary = "查询售后工单列表（支持按customerId联调成员1客户360°）")
    @GetMapping("/orders")
    public ApiResponse<Map<String, Object>> listOrders(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String serviceType,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) Long customerId,
            Authentication auth) {
        return ApiResponse.ok(orderService.searchOrders(keyword, serviceType, status, customerId, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "查询售后工单详情及执行跟踪与合同候选设备")
    @GetMapping("/orders/{id}")
    public ApiResponse<Map<String, Object>> getOrder(@PathVariable Long id) {
        return ApiResponse.ok(orderService.getOrderDetail(id));
    }

    @Operation(summary = "4.6.1 录入售后单（自动带出成员3合同；无偿三包自动进入审核流）")
    @PostMapping("/orders")
    public ApiResponse<Map<String, Object>> createOrder(@Valid @RequestBody AfterSalesDtos.OrderCreateRequest req,
                                                        Authentication auth) {
        return ApiResponse.ok("售后工单已创建", orderService.createOrder(req, loadUser(auth)));
    }

    @Operation(summary = "4.6.1 领导审批无偿三包费用")
    @PostMapping("/orders/{id}/audit")
    public ApiResponse<Map<String, Object>> auditWarranty(@PathVariable Long id,
                                                          @Valid @RequestBody AfterSalesDtos.WarrantyAuditRequest req,
                                                          Authentication auth) {
        return ApiResponse.ok("三包审核结果已生效", orderService.auditWarranty(id, req, loadUser(auth)));
    }

    @Operation(summary = "4.6.1 指派售后受理人员")
    @PostMapping("/orders/{id}/assign")
    public ApiResponse<Map<String, Object>> assignHandler(@PathVariable Long id,
                                                          @Valid @RequestBody AfterSalesDtos.AssignHandlerRequest req) {
        return ApiResponse.ok("已指派售后受理人", orderService.assignHandler(id, req));
    }

    @Operation(summary = "4.6.4.1 录入现场执行跟踪（含外供件厂家型号质量追溯）")
    @PostMapping("/orders/{id}/tracks")
    public ApiResponse<Map<String, Object>> addTrack(@PathVariable Long id,
                                                     @Valid @RequestBody AfterSalesDtos.TrackCreateRequest req,
                                                     Authentication auth) {
        return ApiResponse.ok("现场跟踪记录已保存", orderService.addTrack(id, req, loadUser(auth)));
    }

    @Operation(summary = "4.6.4.1 售后完工选具体设备提交并回写4S台账")
    @PostMapping("/orders/{id}/complete")
    public ApiResponse<Map<String, Object>> completeOrder(@PathVariable Long id,
                                                          @Valid @RequestBody AfterSalesDtos.CompleteOrderRequest req) {
        return ApiResponse.ok("已提交完工并通知片区领导确认分配回访", orderService.completeOrder(id, req));
    }

    @Operation(summary = "4.6.4.2 片区领导确认完工并指派销售员回访")
    @PostMapping("/orders/{id}/assign-eval")
    public ApiResponse<Map<String, Object>> assignEvaluator(@PathVariable Long id,
                                                            @Valid @RequestBody AfterSalesDtos.AssignEvaluatorRequest req,
                                                            Authentication auth) {
        return ApiResponse.ok("已指派回访销售员", orderService.assignEvaluator(id, req, loadUser(auth)));
    }

    @Operation(summary = "4.6.4.2 销售员录入客户满意度回访评价并自动闭单")
    @PostMapping("/orders/{id}/evaluate")
    public ApiResponse<Map<String, Object>> evaluateOrder(@PathVariable Long id,
                                                          @Valid @RequestBody AfterSalesDtos.EvaluateOrderRequest req) {
        return ApiResponse.ok("客户回访评价已归档，工单已自动关闭", orderService.submitEvaluation(id, req));
    }

    @Operation(summary = "查询可关联成员3合同下拉清单")
    @GetMapping("/contracts")
    public ApiResponse<List<Map<String, Object>>> listContracts() {
        return ApiResponse.ok(orderService.listContractsForAfterSales());
    }

    @Operation(summary = "4.6.2/4.6.3 返厂泵与维修进度台账查询")
    @GetMapping("/return-pumps")
    public ApiResponse<List<AsReturnPump>> searchReturnPumps(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String repairType) {
        return ApiResponse.ok(orderService.searchReturnPumps(keyword, repairType));
    }

    @Operation(summary = "新增或更新返厂泵维修进度")
    @PostMapping("/return-pumps")
    public ApiResponse<AsReturnPump> createReturnPump(@Valid @RequestBody AfterSalesDtos.ReturnPumpSaveRequest req) {
        return ApiResponse.ok("返厂泵进度已登记", orderService.saveReturnPump(null, req));
    }

    @Operation(summary = "更新返厂泵维修阶段")
    @PutMapping("/return-pumps/{id}")
    public ApiResponse<AsReturnPump> updateReturnPump(@PathVariable Long id,
                                                      @Valid @RequestBody AfterSalesDtos.ReturnPumpSaveRequest req) {
        return ApiResponse.ok("返厂泵进度已更新", orderService.saveReturnPump(id, req));
    }

    @Operation(summary = "4.6.5 维修泵合同配置与付款情况穿透查询")
    @GetMapping("/pump-detail")
    public ApiResponse<Map<String, Object>> pumpDetail(@RequestParam String contractNo) {
        return ApiResponse.ok(orderService.getContractPumpDetail(contractNo));
    }

    @Operation(summary = "4.6.6 质保期外售后零件呆滞库替代推荐（联调成员2库存）")
    @GetMapping("/part-reduce")
    public ApiResponse<List<Map<String, Object>>> recommendParts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "true") boolean outOfWarranty) {
        return ApiResponse.ok(orderService.recommendStagnantParts(keyword, outOfWarranty));
    }

    @Operation(summary = "4.6.6 售后核销领用呆滞替代零件")
    @PostMapping("/part-reduce/{stagnantId}/consume")
    public ApiResponse<StagnantItemStub> consumePart(@PathVariable Long stagnantId,
                                                     @RequestParam(required = false) String orderNo) {
        return ApiResponse.ok("已成功领用呆滞替代备件并完成降库核销", orderService.consumeStagnantPart(stagnantId, orderNo));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
