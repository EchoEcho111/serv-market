package com.cqpb.servmarket.member3.controller;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Tag(name = "03-成员3：合同附件存储服务")
@RestController
@RequestMapping("/api/member3/files")
public class ContractFileController {

    private final Path uploadDir = Path.of("uploads", "contracts").toAbsolutePath().normalize();

    @Operation(summary = "上传合同附件（PDF/Word/图片）")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择需要上传的合同附件");
        }
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment.bin");
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) {
            ext = originalName.substring(dot);
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            Files.createDirectories(uploadDir);
            Files.copy(file.getInputStream(), uploadDir.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
            return ApiResponse.ok(Map.of(
                    "originalName", originalName,
                    "storedName", storedName,
                    "size", file.getSize()
            ));
        } catch (IOException e) {
            throw new BusinessException(500, "附件保存失败：" + e.getMessage());
        }
    }

    @Operation(summary = "下载合同附件")
    @GetMapping("/{storedName}")
    public ResponseEntity<Resource> download(@PathVariable String storedName,
                                             @RequestParam(required = false) String filename) {
        String safe = Path.of(storedName).getFileName().toString();
        Path filePath = uploadDir.resolve(safe).normalize();
        if (!filePath.startsWith(uploadDir) || !Files.exists(filePath)) {
            throw new BusinessException(404, "合同附件不存在");
        }
        try {
            Resource res = new UrlResource(filePath.toUri());
            String dlName = StringUtils.hasText(filename) ? filename : safe;
            String encoded = URLEncoder.encode(dlName, StandardCharsets.UTF_8).replace("+", "%20");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(res);
        } catch (IOException e) {
            throw new BusinessException(500, "读取附件失败：" + e.getMessage());
        }
    }
}
