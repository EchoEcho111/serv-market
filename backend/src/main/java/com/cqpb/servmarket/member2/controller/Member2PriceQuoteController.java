package com.cqpb.servmarket.member2.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.SalesPriceBook;
import com.cqpb.servmarket.member2.service.PriceQuoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Tag(name = "02-成员2：分部门价格本与快速报价(4.4/4.2.4)")
@RestController
@RequestMapping("/api/member2")
public class Member2PriceQuoteController {

    private final PriceQuoteService service;
    private final SysUserRepository userRepository;

    public Member2PriceQuoteController(PriceQuoteService service, SysUserRepository userRepository) {
        this.service = service;
        this.userRepository = userRepository;
    }

    // ---- 4.4 价格本管理 ----

    @Operation(summary = "按部门与产品大类查询价格本")
    @GetMapping("/price-book")
    public ApiResponse<List<SalesPriceBook>> listPriceBook(
            @RequestParam(defaultValue = "ALL") String deptCode,
            @RequestParam(defaultValue = "ALL") String productType,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.listPriceBook(deptCode, productType, keyword));
    }

    @Operation(summary = "新增价格本条目")
    @PostMapping("/price-book")
    public ApiResponse<SalesPriceBook> createPrice(@Valid @RequestBody SalesDtos.PriceBookSaveRequest req, Authentication auth) {
        return ApiResponse.ok("价格本条目已保存", service.savePriceItem(null, req, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "修改价格本条目")
    @PutMapping("/price-book/{id}")
    public ApiResponse<SalesPriceBook> updatePrice(@PathVariable Long id,
                                                   @Valid @RequestBody SalesDtos.PriceBookSaveRequest req,
                                                   Authentication auth) {
        return ApiResponse.ok("价格本条目已更新", service.savePriceItem(id, req, loadUser(auth).getRoleCode()));
    }

    @Operation(summary = "删除价格本条目")
    @DeleteMapping("/price-book/{id}")
    public ApiResponse<Void> deletePrice(@PathVariable Long id, Authentication auth) {
        service.deletePriceItem(id, loadUser(auth).getRoleCode());
        return ApiResponse.ok("价格本条目已删除", null);
    }

    // ---- 4.2.4 销售报价管理 ----

    @Operation(summary = "加载指定部门的菜单式报价可选产品目录（含库存与呆滞标识）")
    @GetMapping("/quotes/catalog")
    public ApiResponse<List<Map<String, Object>>> quoteCatalog(@RequestParam(defaultValue = "销售处") String deptCode) {
        return ApiResponse.ok(service.getQuoteCatalog(deptCode));
    }

    @Operation(summary = "查询报价单列表")
    @GetMapping("/quotes")
    public ApiResponse<List<Map<String, Object>>> listQuotes(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.listQuotes(keyword));
    }

    @Operation(summary = "查询报价单详情")
    @GetMapping("/quotes/{id}")
    public ApiResponse<Map<String, Object>> quoteDetail(@PathVariable Long id) {
        return ApiResponse.ok(service.getQuoteDetail(id));
    }

    @Operation(summary = "新增报价单（含竞争对手报价与明细自动汇总含税总额）")
    @PostMapping("/quotes")
    public ApiResponse<Map<String, Object>> createQuote(@Valid @RequestBody SalesDtos.QuoteSaveRequest req, Authentication auth) {
        return ApiResponse.ok("报价单生成成功", service.saveQuote(null, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "修改报价单")
    @PutMapping("/quotes/{id}")
    public ApiResponse<Map<String, Object>> updateQuote(@PathVariable Long id,
                                                        @Valid @RequestBody SalesDtos.QuoteSaveRequest req,
                                                        Authentication auth) {
        return ApiResponse.ok("报价单已更新", service.saveQuote(id, req, loadUser(auth).getRealName()));
    }

    @Operation(summary = "删除报价单")
    @DeleteMapping("/quotes/{id}")
    public ApiResponse<Void> deleteQuote(@PathVariable Long id) {
        service.deleteQuote(id);
        return ApiResponse.ok("报价单已删除", null);
    }

    @Operation(summary = "导出报价单CSV明细表")
    @GetMapping("/quotes/{id}/export")
    public ResponseEntity<byte[]> exportQuote(@PathVariable Long id) {
        byte[] bytes = service.exportQuoteCsv(id);
        String fname = URLEncoder.encode("重泵销售报价单_" + id + ".csv", StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fname)
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
