package com.cqpb.servmarket.member1.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.*;
import com.cqpb.servmarket.member1.service.TeamProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "01-成员1：团队片区调动、产品档案与RBAC字典(4.1.2/4.1.3)")
@RestController
@RequestMapping("/api/member1")
public class Member1TeamProductController {

    private final TeamProductService teamProductService;
    private final SysUserRepository userRepository;

    public Member1TeamProductController(TeamProductService teamProductService,
                                        SysUserRepository userRepository) {
        this.teamProductService = teamProductService;
        this.userRepository = userRepository;
    }

    // ---- 4.1.2.1 销售片区 ----

    @Operation(summary = "查询销售片区列表")
    @GetMapping("/areas")
    public ApiResponse<List<Map<String, Object>>> listAreas(@RequestParam(defaultValue = "ALL") String parentDept) {
        return ApiResponse.ok(teamProductService.listAreas(parentDept));
    }

    @Operation(summary = "新建销售片区")
    @PostMapping("/areas")
    public ApiResponse<BaseSalesArea> createArea(@Valid @RequestBody BaseOaDtos.SalesAreaSaveRequest req) {
        return ApiResponse.ok("销售片区已创建", teamProductService.saveArea(null, req));
    }

    @Operation(summary = "修改销售片区")
    @PutMapping("/areas/{id}")
    public ApiResponse<BaseSalesArea> updateArea(@PathVariable Long id,
                                                 @Valid @RequestBody BaseOaDtos.SalesAreaSaveRequest req) {
        return ApiResponse.ok("销售片区已更新", teamProductService.saveArea(id, req));
    }

    @Operation(summary = "删除未被引用的销售片区")
    @DeleteMapping("/areas/{id}")
    public ApiResponse<Void> deleteArea(@PathVariable Long id) {
        teamProductService.deleteArea(id);
        return ApiResponse.ok("销售片区已删除", null);
    }

    // ---- 4.1.2.2 营销人员 & 4.1.2.3 批量调动 ----

    @Operation(summary = "查询营销人员")
    @GetMapping("/marketers")
    public ApiResponse<List<BaseMarketer>> listMarketers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName) {
        return ApiResponse.ok(teamProductService.searchMarketers(keyword, areaName));
    }

    @Operation(summary = "新增营销人员")
    @PostMapping("/marketers")
    public ApiResponse<BaseMarketer> createMarketer(@Valid @RequestBody BaseOaDtos.MarketerSaveRequest req) {
        return ApiResponse.ok("营销人员已录入", teamProductService.saveMarketer(null, req));
    }

    @Operation(summary = "编辑营销人员")
    @PutMapping("/marketers/{id}")
    public ApiResponse<BaseMarketer> updateMarketer(@PathVariable Long id,
                                                    @Valid @RequestBody BaseOaDtos.MarketerSaveRequest req) {
        return ApiResponse.ok("营销人员已更新", teamProductService.saveMarketer(id, req));
    }

    @Operation(summary = "删除营销人员")
    @DeleteMapping("/marketers/{id}")
    public ApiResponse<Void> deleteMarketer(@PathVariable Long id) {
        teamProductService.deleteMarketer(id);
        return ApiResponse.ok("营销人员已删除", null);
    }

    @Operation(summary = "事务内批量跨片区调动营销人员并留痕")
    @PostMapping("/marketers/batch-transfer")
    public ApiResponse<List<BaseTransferLog>> batchTransfer(@Valid @RequestBody BaseOaDtos.BatchTransferRequest req,
                                                            Authentication auth) {
        List<BaseTransferLog> logs = teamProductService.batchTransfer(req, loadUser(auth).getRealName());
        return ApiResponse.ok("已完成 " + logs.size() + " 名人员跨片区调动", logs);
    }

    @Operation(summary = "查询片区人员调动历史轨迹")
    @GetMapping("/transfer-logs")
    public ApiResponse<List<BaseTransferLog>> transferLogs() {
        return ApiResponse.ok(teamProductService.listTransferLogs());
    }

    // ---- 4.1.3 三类产品档案 ----

    @Operation(summary = "按分类（单体设备/备品备件/设备成套）查询产品档案")
    @GetMapping("/products")
    public ApiResponse<Map<String, Object>> searchProducts(
            @RequestParam(defaultValue = "ALL") String productType,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(teamProductService.searchProducts(productType, keyword));
    }

    @Operation(summary = "新增产品档案（支持多附件技术样本）")
    @PostMapping("/products")
    public ApiResponse<BaseProduct> createProduct(@Valid @RequestBody BaseOaDtos.ProductSaveRequest req) {
        return ApiResponse.ok("产品档案已保存", teamProductService.saveProduct(null, req));
    }

    @Operation(summary = "编辑产品档案")
    @PutMapping("/products/{id}")
    public ApiResponse<BaseProduct> updateProduct(@PathVariable Long id,
                                                  @Valid @RequestBody BaseOaDtos.ProductSaveRequest req) {
        return ApiResponse.ok("产品档案已更新", teamProductService.saveProduct(id, req));
    }

    @Operation(summary = "删除产品档案")
    @DeleteMapping("/products/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) {
        teamProductService.deleteProduct(id);
        return ApiResponse.ok("产品档案已删除", null);
    }

    // ---- 系统账号RBAC与数据字典 ----

    @Operation(summary = "查询全系统RBAC账号")
    @GetMapping("/users")
    public ApiResponse<List<Map<String, Object>>> listUsers() {
        return ApiResponse.ok(teamProductService.listUsers());
    }

    @Operation(summary = "新增系统RBAC账号")
    @PostMapping("/users")
    public ApiResponse<Map<String, Object>> createUser(@Valid @RequestBody BaseOaDtos.SysUserCreateRequest req,
                                                       Authentication auth) {
        return ApiResponse.ok("系统账号已创建", teamProductService.createUser(req, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "修改账号角色、部门、片区及启停状态")
    @PutMapping("/users/{id}")
    public ApiResponse<Map<String, Object>> updateUser(@PathVariable Long id,
                                                       @Valid @RequestBody BaseOaDtos.SysUserUpdateRequest req,
                                                       Authentication auth) {
        return ApiResponse.ok("账号权限已更新", teamProductService.updateUser(id, req, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "查询系统数据字典")
    @GetMapping("/dicts")
    public ApiResponse<List<SysDictItem>> listDicts(@RequestParam(defaultValue = "ALL") String dictType) {
        return ApiResponse.ok(teamProductService.listDicts(dictType));
    }

    @Operation(summary = "新增系统数据字典项")
    @PostMapping("/dicts")
    public ApiResponse<SysDictItem> createDict(@Valid @RequestBody BaseOaDtos.DictSaveRequest req, Authentication auth) {
        return ApiResponse.ok("字典项已保存", teamProductService.saveDict(null, req, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "删除系统数据字典项")
    @DeleteMapping("/dicts/{id}")
    public ApiResponse<Void> deleteDict(@PathVariable Long id, Authentication auth) {
        teamProductService.deleteDict(id, loadUser(auth).getRoleCode());
        return ApiResponse.ok("字典项已删除", null);
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
