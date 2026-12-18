package com.cqpb.servmarket.member4.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.service.FourSService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "04-成员4：4S设备台账、主动维保计划、维修经验库与附件(4.6.7)")
@RestController
@RequestMapping("/api/member4")
public class Member4FourSController {

    private final Path uploadDir = Paths.get("uploads", "member4").toAbsolutePath().normalize();
    private final FourSService fourSService;
    private final SysUserRepository userRepository;

    public Member4FourSController(FourSService fourSService, SysUserRepository userRepository) throws IOException {
        this.fourSService = fourSService;
        this.userRepository = userRepository;
        Files.createDirectories(uploadDir);
    }

    @Operation(summary = "4.6.7.1 查询4S全厂已售设备台账")
    @GetMapping("/equipments")
    public ApiResponse<List<Map<String, Object>>> searchEquipments(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String productType) {
        return ApiResponse.ok(fourSService.searchEquipments(keyword, productType));
    }

    @Operation(summary = "4.6.7.1 查询单台设备全生命周期维修与外供件追溯履历")
    @GetMapping("/equipments/{id}/history")
    public ApiResponse<Map<String, Object>> equipmentHistory(@PathVariable Long id) {
        return ApiResponse.ok(fourSService.getEquipmentHistory(id));
    }

    @Operation(summary = "新增4S设备档案")
    @PostMapping("/equipments")
    public ApiResponse<AsEquipmentLedger> createEquipment(@Valid @RequestBody AfterSalesDtos.EquipmentSaveRequest req) {
        return ApiResponse.ok("设备台账已建立", fourSService.saveEquipment(null, req));
    }

    @Operation(summary = "更新4S设备档案")
    @PutMapping("/equipments/{id}")
    public ApiResponse<AsEquipmentLedger> updateEquipment(@PathVariable Long id,
                                                          @Valid @RequestBody AfterSalesDtos.EquipmentSaveRequest req) {
        return ApiResponse.ok("设备台账已更新", fourSService.saveEquipment(id, req));
    }

    @Operation(summary = "4.6.7.2 查询大类/单机主动维保计划")
    @GetMapping("/maint-plans")
    public ApiResponse<Map<String, Object>> searchPlans(
            @RequestParam(defaultValue = "ALL") String planScope,
            @RequestParam(defaultValue = "ALL") String productCategory) {
        return ApiResponse.ok(fourSService.searchMaintPlans(planScope, productCategory));
    }

    @Operation(summary = "新增维保计划（同设备大类强制校验仅1套）")
    @PostMapping("/maint-plans")
    public ApiResponse<AsMaintPlan> createPlan(@Valid @RequestBody AfterSalesDtos.MaintPlanSaveRequest req) {
        return ApiResponse.ok("维保计划已保存", fourSService.saveMaintPlan(null, req));
    }

    @Operation(summary = "修改维保计划")
    @PutMapping("/maint-plans/{id}")
    public ApiResponse<AsMaintPlan> updatePlan(@PathVariable Long id,
                                               @Valid @RequestBody AfterSalesDtos.MaintPlanSaveRequest req) {
        return ApiResponse.ok("维保计划已更新", fourSService.saveMaintPlan(id, req));
    }

    @Operation(summary = "删除维保计划")
    @DeleteMapping("/maint-plans/{id}")
    public ApiResponse<Void> deletePlan(@PathVariable Long id) {
        fourSService.deleteMaintPlan(id);
        return ApiResponse.ok("维保计划已删除", null);
    }

    @Operation(summary = "手动触发4S主动维保到期扫描与备件清单提醒")
    @PostMapping("/maint-plans/scan")
    public ApiResponse<Map<String, Object>> scanPlans() {
        return ApiResponse.ok("到期维保扫描完成", fourSService.scanDueMaintPlans());
    }

    @Operation(summary = "导出4S维保计划与备件清单CSV")
    @GetMapping("/maint-plans/export")
    public ResponseEntity<byte[]> exportPlans() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("cqpb_4s_maint_plans.csv", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(fourSService.exportMaintPlansCsv());
    }

    @Operation(summary = "4.6.7.3 全文检索售后维修经验知识库")
    @GetMapping("/experiences")
    public ApiResponse<List<AsExperience>> searchExperiences(
            @RequestParam(defaultValue = "ALL") String deviceType,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(fourSService.searchExperiences(deviceType, keyword));
    }

    @Operation(summary = "新增维修经验案例")
    @PostMapping("/experiences")
    public ApiResponse<AsExperience> createExperience(@Valid @RequestBody AfterSalesDtos.ExperienceSaveRequest req,
                                                      Authentication auth) {
        return ApiResponse.ok("维修经验案例已沉淀入库", fourSService.saveExperience(null, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "编辑维修经验案例")
    @PutMapping("/experiences/{id}")
    public ApiResponse<AsExperience> updateExperience(@PathVariable Long id,
                                                      @Valid @RequestBody AfterSalesDtos.ExperienceSaveRequest req,
                                                      Authentication auth) {
        return ApiResponse.ok("维修经验案例已更新", fourSService.saveExperience(id, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "删除维修经验案例")
    @DeleteMapping("/experiences/{id}")
    public ApiResponse<Void> deleteExperience(@PathVariable Long id) {
        fourSService.deleteExperience(id);
        return ApiResponse.ok("案例已删除", null);
    }

    @Operation(summary = "上传售后方案/换件清单/现场故障照片附件")
    @PostMapping(value = "/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new BusinessException("上传文件不能为空");
        String original = file.getOriginalFilename() == null ? "file.bin" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String safe = original.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
        String stored = UUID.randomUUID().toString().substring(0, 8) + "_" + safe;
        file.transferTo(uploadDir.resolve(stored));
        return ApiResponse.ok("附件上传成功", Map.of("originalName", original, "storedName", stored, "size", file.getSize()));
    }

    @Operation(summary = "下载成员4模块附件")
    @GetMapping("/files/download/{storedName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String storedName) throws IOException {
        if (storedName.contains("..") || storedName.contains("/") || storedName.contains("\\")) {
            throw new BusinessException(400, "非法文件名");
        }
        Path target = uploadDir.resolve(storedName).normalize();
        if (!Files.exists(target)) throw new BusinessException(404, "附件不存在");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(storedName, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new UrlResource(target.toUri()));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
