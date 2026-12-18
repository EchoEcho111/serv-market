package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.SalesVisit;
import com.cqpb.servmarket.member2.repository.SalesBidRepository;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.SalesQuoteRepository;
import com.cqpb.servmarket.member2.repository.SalesVisitRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member2.service.OpportunityVisitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "02-成员2：客户来访与销售机会协作(4.2.1/4.2.2)")
@RestController
@RequestMapping("/api/member2")
public class Member2OpportunityController {

    private final OpportunityVisitService service;
    private final SalesOpportunityStubRepository oppRepository;
    private final SalesVisitRepository visitRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final SalesQuoteRepository quoteRepository;
    private final SalesBidRepository bidRepository;
    private final SysUserRepository userRepository;

    public Member2OpportunityController(OpportunityVisitService service,
                                        SalesOpportunityStubRepository oppRepository,
                                        SalesVisitRepository visitRepository,
                                        StagnantItemStubRepository stagnantRepository,
                                        SalesQuoteRepository quoteRepository,
                                        SalesBidRepository bidRepository,
                                        SysUserRepository userRepository) {
        this.service = service;
        this.oppRepository = oppRepository;
        this.visitRepository = visitRepository;
        this.stagnantRepository = stagnantRepository;
        this.quoteRepository = quoteRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
    }

    @Operation(summary = "成员2全模块实时状态概览")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "owner", "成员2",
                "chapters", "4.2 销售管理（4.2.1～4.2.6）、4.4 价格本管理",
                "stage", "PRODUCTION_READY",
                "visitCount", visitRepository.count(),
                "opportunityCount", oppRepository.count(),
                "quoteCount", quoteRepository.count(),
                "bidCount", bidRepository.count(),
                "lockedStagnantCount", stagnantRepository.findByStatus("LOCKED").size()
        ));
    }

    // ---- 4.2.1 客户来访管理 ----

    @Operation(summary = "查询客户来访列表")
    @GetMapping("/visits")
    public ApiResponse<List<SalesVisit>> listVisits(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String areaName,
            @RequestParam(required = false) Long customerId) {
        return ApiResponse.ok(service.searchVisits(keyword, areaName, customerId));
    }

    @Operation(summary = "新增客户来访登记")
    @PostMapping("/visits")
    public ApiResponse<SalesVisit> createVisit(@Valid @RequestBody SalesDtos.VisitSaveRequest req, Authentication auth) {
        return ApiResponse.ok("来访登记成功", service.createVisit(req, loadUser(auth)));
    }

    @Operation(summary = "修改客户来访登记")
    @PutMapping("/visits/{id}")
    public ApiResponse<SalesVisit> updateVisit(@PathVariable Long id,
                                               @Valid @RequestBody SalesDtos.VisitSaveRequest req,
                                               Authentication auth) {
        return ApiResponse.ok("来访记录已更新", service.updateVisit(id, req, loadUser(auth)));
    }

    @Operation(summary = "删除客户来访记录")
    @DeleteMapping("/visits/{id}")
    public ApiResponse<Void> deleteVisit(@PathVariable Long id) {
        service.deleteVisit(id);
        return ApiResponse.ok("来访记录已删除", null);
    }

    // ---- 4.2.2 销售机会管理 ----

    @Operation(summary = "查询可供合同关联的未关闭销售机会（供成员3合同管理联调）")
    @GetMapping("/opportunities/available")
    public ApiResponse<List<SalesOpportunityStub>> listAvailableOpportunities() {
        return ApiResponse.ok(oppRepository.findByStatusNot("CLOSED"));
    }

    @Operation(summary = "多条件查询销售机会列表与状态统计")
    @GetMapping("/opportunities")
    public ApiResponse<Map<String, Object>> listOpportunities(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String areaName,
            @RequestParam(required = false) Long customerId) {
        return ApiResponse.ok(service.searchOpportunities(keyword, status, areaName, customerId));
    }

    @Operation(summary = "查询销售机会完整详情（含传递片区、跟踪员工与跟踪记录）")
    @GetMapping("/opportunities/{id}")
    public ApiResponse<Map<String, Object>> getOppDetail(@PathVariable Long id) {
        return ApiResponse.ok(service.getOpportunityDetail(id));
    }

    @Operation(summary = "新增销售机会（支持临时客户名）")
    @PostMapping("/opportunities")
    public ApiResponse<Map<String, Object>> createOpp(@Valid @RequestBody SalesDtos.OpportunitySaveRequest req, Authentication auth) {
        return ApiResponse.ok("销售机会已登记", service.createOpportunity(req, loadUser(auth)));
    }

    @Operation(summary = "修改草稿态销售机会（已提交后自动锁定不可改）")
    @PutMapping("/opportunities/{id}")
    public ApiResponse<Map<String, Object>> updateOpp(@PathVariable Long id,
                                                      @Valid @RequestBody SalesDtos.OpportunitySaveRequest req,
                                                      Authentication auth) {
        return ApiResponse.ok("销售机会已更新", service.updateOpportunity(id, req, loadUser(auth)));
    }

    @Operation(summary = "删除草稿态销售机会（已提交后自动锁定不可删）")
    @DeleteMapping("/opportunities/{id}")
    public ApiResponse<Void> deleteOpp(@PathVariable Long id) {
        service.deleteOpportunity(id);
        return ApiResponse.ok("销售机会已删除", null);
    }

    @Operation(summary = "提交销售机会至片区负责人（提交后锁定不可改删）")
    @PostMapping("/opportunities/{id}/submit")
    public ApiResponse<Map<String, Object>> submitOpp(@PathVariable Long id) {
        return ApiResponse.ok("机会已提交并锁定", service.submitOpportunity(id));
    }

    @Operation(summary = "跨片区多选传递共享销售机会（4.2.2.2）")
    @PostMapping("/opportunities/{id}/share-areas")
    public ApiResponse<Map<String, Object>> shareAreas(@PathVariable Long id,
                                                       @Valid @RequestBody SalesDtos.ShareAreasRequest req,
                                                       Authentication auth) {
        return ApiResponse.ok("已传递共享至目标片区", service.shareAreas(id, req, loadUser(auth)));
    }

    @Operation(summary = "分配销售机会给多名员工共同跟踪（4.2.2.2）")
    @PostMapping("/opportunities/{id}/assign")
    public ApiResponse<Map<String, Object>> assignUsers(@PathVariable Long id,
                                                        @Valid @RequestBody SalesDtos.AssignUsersRequest req,
                                                        Authentication auth) {
        return ApiResponse.ok("跟踪员工分配成功", service.assignUsers(id, req, loadUser(auth)));
    }

    @Operation(summary = "关闭销售机会（支持片区领导关闭与成员3签单回调）")
    @PostMapping("/opportunities/{id}/close")
    public ApiResponse<Map<String, Object>> closeOpp(@PathVariable Long id,
                                                     @RequestBody(required = false) SalesDtos.CloseOppRequest req) {
        String reason = req != null ? req.reason() : "已签合同或领导评估关闭";
        return ApiResponse.ok("销售机会已关闭", service.closeOpportunity(id, reason));
    }

    @Operation(summary = "录入销售机会状态跟踪记录（4.2.2.3）")
    @PostMapping("/opportunities/{id}/tracks")
    public ApiResponse<Map<String, Object>> addTrack(@PathVariable Long id,
                                                     @Valid @RequestBody SalesDtos.TrackCreateRequest req,
                                                     Authentication auth) {
        return ApiResponse.ok("跟踪记录已保存", service.addTrack(id, req, loadUser(auth)));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
