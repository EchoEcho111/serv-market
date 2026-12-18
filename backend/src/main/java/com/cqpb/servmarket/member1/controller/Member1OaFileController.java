package com.cqpb.servmarket.member1.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.OaCompanyInfo;
import com.cqpb.servmarket.member1.entity.OaItinerary;
import com.cqpb.servmarket.member1.entity.OaWeeklyReport;
import com.cqpb.servmarket.member1.service.OaCollabService;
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

@Tag(name = "01-成员1：公司信息发布、日常协同办公与通用附件(4.7/4.8)")
@RestController
@RequestMapping("/api/member1")
public class Member1OaFileController {

    private final Path uploadDir = Paths.get("uploads", "member1").toAbsolutePath().normalize();
    private final OaCollabService oaService;
    private final SysUserRepository userRepository;

    public Member1OaFileController(OaCollabService oaService, SysUserRepository userRepository) throws IOException {
        this.oaService = oaService;
        this.userRepository = userRepository;
        Files.createDirectories(uploadDir);
    }

    // ---- 4.7 公司信息发布与查询 ----

    @Operation(summary = "查询公司信息与资料公告")
    @GetMapping("/company-info")
    public ApiResponse<Map<String, Object>> searchInfo(
            @RequestParam(defaultValue = "ALL") String infoType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String status,
            Authentication auth) {
        return ApiResponse.ok(oaService.searchCompanyInfo(infoType, keyword, status, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "查阅公司信息详情并累加阅读次数")
    @GetMapping("/company-info/{id}")
    public ApiResponse<OaCompanyInfo> viewInfo(@PathVariable Long id) {
        return ApiResponse.ok(oaService.viewCompanyInfo(id));
    }

    @Operation(summary = "发布或存草稿公司信息")
    @PostMapping("/company-info")
    public ApiResponse<OaCompanyInfo> createInfo(@Valid @RequestBody BaseOaDtos.CompanyInfoSaveRequest req, Authentication auth) {
        return ApiResponse.ok("公司信息已发布/保存", oaService.saveCompanyInfo(null, req, loadUser(auth)));
    }

    @Operation(summary = "编辑公司信息")
    @PutMapping("/company-info/{id}")
    public ApiResponse<OaCompanyInfo> updateInfo(@PathVariable Long id,
                                                 @Valid @RequestBody BaseOaDtos.CompanyInfoSaveRequest req,
                                                 Authentication auth) {
        return ApiResponse.ok("公司信息已更新", oaService.saveCompanyInfo(id, req, loadUser(auth)));
    }

    @Operation(summary = "删除公司信息")
    @DeleteMapping("/company-info/{id}")
    public ApiResponse<Void> deleteInfo(@PathVariable Long id, Authentication auth) {
        oaService.deleteCompanyInfo(id, loadUser(auth).getRoleCode());
        return ApiResponse.ok("公司信息已删除", null);
    }

    // ---- 4.8.1 去向管理与看板 ----

    @Operation(summary = "查询营销去向看板或个人去向")
    @GetMapping("/itineraries")
    public ApiResponse<List<OaItinerary>> listItineraries(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            Authentication auth) {
        return ApiResponse.ok(oaService.searchItineraries(keyword, areaName, mineOnly, loadUser(auth)));
    }

    @Operation(summary = "新建个人去向计划")
    @PostMapping("/itineraries")
    public ApiResponse<OaItinerary> createItinerary(@Valid @RequestBody BaseOaDtos.ItinerarySaveRequest req, Authentication auth) {
        return ApiResponse.ok("去向记录已保存", oaService.saveItinerary(null, req, loadUser(auth)));
    }

    @Operation(summary = "更新个人去向计划/实际去向说明")
    @PutMapping("/itineraries/{id}")
    public ApiResponse<OaItinerary> updateItinerary(@PathVariable Long id,
                                                    @Valid @RequestBody BaseOaDtos.ItinerarySaveRequest req,
                                                    Authentication auth) {
        return ApiResponse.ok("去向记录已更新", oaService.saveItinerary(id, req, loadUser(auth)));
    }

    @Operation(summary = "提交个人去向至团队看板")
    @PostMapping("/itineraries/{id}/submit")
    public ApiResponse<OaItinerary> submitItinerary(@PathVariable Long id, Authentication auth) {
        return ApiResponse.ok("去向已提交", oaService.submitItinerary(id, loadUser(auth)));
    }

    @Operation(summary = "删除个人去向")
    @DeleteMapping("/itineraries/{id}")
    public ApiResponse<Void> deleteItinerary(@PathVariable Long id, Authentication auth) {
        oaService.deleteItinerary(id, loadUser(auth));
        return ApiResponse.ok("去向已删除", null);
    }

    @Operation(summary = "导出营销去向CSV/Excel台账")
    @GetMapping("/itineraries/export")
    public ResponseEntity<byte[]> exportItineraries(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            Authentication auth) {
        byte[] bytes = oaService.exportItinerariesCsv(keyword, areaName, mineOnly, loadUser(auth));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("cqpb_itineraries.csv", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bytes);
    }

    // ---- 4.8.2 周报管理与领导审阅 ----

    @Operation(summary = "查询周报列表（普通员工仅见本人，领导可见片区/全员周报）")
    @GetMapping("/weekly-reports")
    public ApiResponse<Map<String, Object>> listReports(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            Authentication auth) {
        return ApiResponse.ok(oaService.searchWeeklyReports(keyword, areaName, mineOnly, loadUser(auth)));
    }

    @Operation(summary = "新建个人周报草稿")
    @PostMapping("/weekly-reports")
    public ApiResponse<OaWeeklyReport> createReport(@Valid @RequestBody BaseOaDtos.WeeklyReportSaveRequest req, Authentication auth) {
        return ApiResponse.ok("周报草稿已保存", oaService.saveWeeklyReport(null, req, loadUser(auth)));
    }

    @Operation(summary = "修改个人周报草稿")
    @PutMapping("/weekly-reports/{id}")
    public ApiResponse<OaWeeklyReport> updateReport(@PathVariable Long id,
                                                    @Valid @RequestBody BaseOaDtos.WeeklyReportSaveRequest req,
                                                    Authentication auth) {
        return ApiResponse.ok("周报已更新", oaService.saveWeeklyReport(id, req, loadUser(auth)));
    }

    @Operation(summary = "提交个人周报给领导审阅")
    @PostMapping("/weekly-reports/{id}/submit")
    public ApiResponse<OaWeeklyReport> submitReport(@PathVariable Long id, Authentication auth) {
        return ApiResponse.ok("周报已提交", oaService.submitWeeklyReport(id, loadUser(auth)));
    }

    @Operation(summary = "领导审阅并批注下属周报")
    @PostMapping("/weekly-reports/{id}/review")
    public ApiResponse<OaWeeklyReport> reviewReport(@PathVariable Long id,
                                                    @Valid @RequestBody BaseOaDtos.WeeklyReportReviewRequest req,
                                                    Authentication auth) {
        return ApiResponse.ok("审阅批注已保存", oaService.reviewWeeklyReport(id, req, loadUser(auth)));
    }

    @Operation(summary = "导出员工周报汇总CSV/Excel")
    @GetMapping("/weekly-reports/export")
    public ResponseEntity<byte[]> exportReports(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String areaName,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            Authentication auth) {
        byte[] bytes = oaService.exportWeeklyReportsCsv(keyword, areaName, mineOnly, loadUser(auth));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("cqpb_weekly_reports.csv", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bytes);
    }

    // ---- 通用附件上传与下载 ----

    @Operation(summary = "上传产品样本或公司政策资料附件")
    @PostMapping(value = "/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new BusinessException("上传文件不能为空");
        String original = file.getOriginalFilename() == null ? "document.bin" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String safe = original.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
        String stored = UUID.randomUUID().toString().substring(0, 8) + "_" + safe;
        file.transferTo(uploadDir.resolve(stored));
        return ApiResponse.ok("附件上传成功", Map.of(
                "originalName", original,
                "storedName", stored,
                "size", file.getSize()
        ));
    }

    @Operation(summary = "下载成员1模块附件")
    @GetMapping("/files/download/{storedName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String storedName) throws IOException {
        if (storedName.contains("..") || storedName.contains("/") || storedName.contains("\\")) {
            throw new BusinessException(400, "非法文件名");
        }
        Path target = uploadDir.resolve(storedName).normalize();
        if (!Files.exists(target)) {
            throw new BusinessException(404, "附件不存在");
        }
        Resource resource = new UrlResource(target.toUri());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(storedName, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
