package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Tag(name = "02-成员2：售前与投标附件服务")
@RestController
@RequestMapping("/api/member2/files")
public class Member2FileController {

    private final Path uploadDir = Path.of("uploads", "sales").toAbsolutePath().normalize();

    @Operation(summary = "上传跟踪记录/投标技术方案/报价单/总结附件")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的附件文件");
        }
        String original = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file.bin");
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) ext = original.substring(dot);
        String stored = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            Files.createDirectories(uploadDir);
            Files.copy(file.getInputStream(), uploadDir.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
            return ApiResponse.ok(Map.of("originalName", original, "storedName", stored, "size", file.getSize()));
        } catch (IOException e) {
            throw new BusinessException(500, "附件保存失败：" + e.getMessage());
        }
    }

    @Operation(summary = "下载成员2售前/标书附件")
    @GetMapping("/{storedName}")
    public ResponseEntity<Resource> download(@PathVariable String storedName,
                                             @RequestParam(required = false) String filename) {
        String safe = Path.of(storedName).getFileName().toString();
        Path filePath = uploadDir.resolve(safe).normalize();
        if (!filePath.startsWith(uploadDir) || !Files.exists(filePath)) {
            throw new BusinessException(404, "附件不存在");
        }
        try {
            Resource res = new UrlResource(filePath.toUri());
            String dl = StringUtils.hasText(filename) ? filename : safe;
            String encoded = URLEncoder.encode(dl, StandardCharsets.UTF_8).replace("+", "%20");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(res);
        } catch (IOException e) {
            throw new BusinessException(500, "下载失败：" + e.getMessage());
        }
    }
}
