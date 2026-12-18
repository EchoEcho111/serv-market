package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.InvStock;
import com.cqpb.servmarket.member2.entity.SalesBid;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member2.service.BidService;
import com.cqpb.servmarket.member2.service.InventoryReduceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Tag(name = "02-成员2：库存查询、7参数降库与投标管理(4.2.3/4.2.5/4.2.6)")
@RestController
@RequestMapping("/api/member2")
public class Member2InventoryBidController {

    private final InventoryReduceService inventoryService;
    private final BidService bidService;
    private final StagnantItemStubRepository stagnantRepository;
    private final SysUserRepository userRepository;

    public Member2InventoryBidController(InventoryReduceService inventoryService,
                                         BidService bidService,
                                         StagnantItemStubRepository stagnantRepository,
                                         SysUserRepository userRepository) {
        this.inventoryService = inventoryService;
        this.bidService = bidService;
        this.stagnantRepository = stagnantRepository;
        this.userRepository = userRepository;
    }

    // ---- 4.2.3 销售库存查询 ----

    @Operation(summary = "查询成品与零件库存及预计交货期")
    @GetMapping("/inventory/stock")
    public ApiResponse<List<InvStock>> searchStock(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String category) {
        return ApiResponse.ok(inventoryService.searchStock(keyword, category));
    }

    // ---- 4.2.5 销售降库管理 ----

    @Operation(summary = "查询已降库锁定的呆滞产品（供成员3合同明细选择）")
    @GetMapping("/stagnant/locked")
    public ApiResponse<List<StagnantItemStub>> listLockedStagnantItems() {
        return ApiResponse.ok(stagnantRepository.findByStatus("LOCKED"));
    }

    @Operation(summary = "按7项技术参数多条件检索呆滞库替代品（4.2.5）")
    @GetMapping("/stagnant/search")
    public ApiResponse<Map<String, Object>> searchStagnant(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) BigDecimal minCaliber,
            @RequestParam(required = false) BigDecimal maxCaliber,
            @RequestParam(required = false) BigDecimal minPower,
            @RequestParam(required = false) BigDecimal maxPower,
            @RequestParam(required = false) BigDecimal minFlow,
            @RequestParam(required = false) BigDecimal maxFlow,
            @RequestParam(required = false) BigDecimal minHead,
            @RequestParam(required = false) BigDecimal maxHead,
            @RequestParam(required = false) String filterMaterial,
            @RequestParam(required = false) BigDecimal minInletPressure,
            @RequestParam(required = false) BigDecimal minOutletPressure,
            @RequestParam(defaultValue = "false") boolean includeLockedMine,
            Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok(inventoryService.searchStagnant(
                keyword, minCaliber, maxCaliber, minPower, maxPower,
                minFlow, maxFlow, minHead, maxHead, filterMaterial,
                minInletPressure, minOutletPressure, includeLockedMine,
                u.getUsername(), u.getRoleCode()));
    }

    @Operation(summary = "领导维护呆滞设备指导价（4.2.5）")
    @PutMapping("/stagnant/{id}/price")
    public ApiResponse<StagnantItemStub> updateStagnantPrice(@PathVariable Long id,
                                                             @Valid @RequestBody SalesDtos.StagnantPriceRequest req,
                                                             Authentication auth) {
        return ApiResponse.ok("呆滞指导价已更新",
                inventoryService.updateStagnantPrice(id, req.stagnantPrice(), loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "执行降库锁定（@Version乐观锁保护，锁后其他销售不可见且同步成员3合同细目）")
    @PostMapping("/stagnant/{id}/reduce")
    public ApiResponse<StagnantItemStub> reduceStagnant(@PathVariable Long id, Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("降库锁定成功，已同步至成员3合同细目可选库",
                inventoryService.reduceAndLock(id, u.getUsername(), u.getRealName()));
    }

    @Operation(summary = "释放未签约的呆滞降库锁定")
    @PostMapping("/stagnant/{id}/release")
    public ApiResponse<StagnantItemStub> releaseStagnant(@PathVariable Long id, Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("已释放降库锁定",
                inventoryService.releaseLock(id, u.getUsername(), u.getRoleCode()));
    }

    // ---- 4.2.6 投标管理 ----

    @Operation(summary = "查询投标申请与总结列表")
    @GetMapping("/bids")
    public ApiResponse<Map<String, Object>> listBids(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String approvalStatus,
            @RequestParam(defaultValue = "ALL") String bidResult,
            Authentication auth) {
        return ApiResponse.ok(bidService.searchBids(keyword, approvalStatus, bidResult, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "新建投标申请")
    @PostMapping("/bids")
    public ApiResponse<SalesBid> createBid(@Valid @RequestBody SalesDtos.BidSaveRequest req, Authentication auth) {
        return ApiResponse.ok("投标申请已保存", bidService.saveBid(null, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "修改草稿或退回态投标申请")
    @PutMapping("/bids/{id}")
    public ApiResponse<SalesBid> updateBid(@PathVariable Long id,
                                           @Valid @RequestBody SalesDtos.BidSaveRequest req,
                                           Authentication auth) {
        return ApiResponse.ok("投标申请已更新", bidService.saveBid(id, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "删除草稿或退回态投标申请")
    @DeleteMapping("/bids/{id}")
    public ApiResponse<Void> deleteBid(@PathVariable Long id) {
        bidService.deleteBid(id);
        return ApiResponse.ok("投标申请已删除", null);
    }

    @Operation(summary = "提交标书申请进入领导审批")
    @PostMapping("/bids/{id}/submit")
    public ApiResponse<SalesBid> submitBid(@PathVariable Long id) {
        return ApiResponse.ok("投标申请已提交领导审批", bidService.submitBid(id));
    }

    @Operation(summary = "领导审批通过或退回标书")
    @PostMapping("/bids/{id}/approve")
    public ApiResponse<SalesBid> approveBid(@PathVariable Long id,
                                            @Valid @RequestBody SalesDtos.BidApproveRequest req,
                                            Authentication auth) {
        SysUser u = loadUser(auth);
        return ApiResponse.ok("审批结果已生效", bidService.approveBid(id, req, u.getRealName(), u.getRoleCode()));
    }

    @Operation(summary = "填报投标总结并自动联动销售机会状态（已中/未中/流标/废标）")
    @PostMapping("/bids/{id}/summary")
    public ApiResponse<Map<String, Object>> submitSummary(@PathVariable Long id,
                                                          @Valid @RequestBody SalesDtos.BidSummaryRequest req) {
        return ApiResponse.ok("投标总结已归档", bidService.submitSummary(id, req));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
