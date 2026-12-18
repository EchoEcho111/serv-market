package com.cqpb.servmarket.member2.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.*;
import com.cqpb.servmarket.member2.repository.InvStockRepository;
import com.cqpb.servmarket.member2.repository.SalesPriceBookRepository;
import com.cqpb.servmarket.member2.repository.SalesQuoteRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class PriceQuoteService {

    private static final Set<String> PRICE_EDIT_ROLES = Set.of("ADMIN", "DEPT_MGR", "EXEC_LEAD", "CFO", "SALES_CLERK");

    private final SalesPriceBookRepository priceBookRepository;
    private final SalesQuoteRepository quoteRepository;
    private final InvStockRepository stockRepository;
    private final StagnantItemStubRepository stagnantRepository;

    public PriceQuoteService(SalesPriceBookRepository priceBookRepository,
                             SalesQuoteRepository quoteRepository,
                             InvStockRepository stockRepository,
                             StagnantItemStubRepository stagnantRepository) {
        this.priceBookRepository = priceBookRepository;
        this.quoteRepository = quoteRepository;
        this.stockRepository = stockRepository;
        this.stagnantRepository = stagnantRepository;
    }

    // ==================== 4.4 价格本管理（分部门独立定价） ====================

    @Transactional(readOnly = true)
    public List<SalesPriceBook> listPriceBook(String deptCode, String productType, String keyword) {
        List<SalesPriceBook> list;
        if (StringUtils.hasText(deptCode) && !"ALL".equalsIgnoreCase(deptCode)
                && StringUtils.hasText(productType) && !"ALL".equalsIgnoreCase(productType)) {
            list = priceBookRepository.findByDeptCodeAndProductTypeOrderByIdAsc(deptCode, productType);
        } else if (StringUtils.hasText(deptCode) && !"ALL".equalsIgnoreCase(deptCode)) {
            list = priceBookRepository.findByDeptCodeOrderByProductTypeAscIdAsc(deptCode);
        } else {
            list = priceBookRepository.findAll();
        }
        if (StringUtils.hasText(keyword)) {
            String lk = keyword.trim().toLowerCase();
            return list.stream().filter(p ->
                    p.getProductCode().toLowerCase().contains(lk)
                            || p.getProductName().toLowerCase().contains(lk)
                            || p.getProductModel().toLowerCase().contains(lk)
            ).toList();
        }
        return list;
    }

    @Transactional
    public SalesPriceBook savePriceItem(Long id, SalesDtos.PriceBookSaveRequest req, String roleCode) {
        if (!PRICE_EDIT_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "当前角色无权维护价格本，需由部门负责人/内勤/领导操作");
        }
        SalesPriceBook p;
        if (id != null) {
            p = priceBookRepository.findById(id).orElseThrow(() -> new BusinessException(404, "价格本条目不存在"));
            priceBookRepository.findByDeptCodeAndProductCode(req.deptCode().trim(), req.productCode().trim())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new BusinessException("同一部门下产品编码已存在：" + req.productCode());
                    });
        } else {
            if (priceBookRepository.findByDeptCodeAndProductCode(req.deptCode().trim(), req.productCode().trim()).isPresent()) {
                throw new BusinessException("部门[" + req.deptCode() + "]已存在产品编码：" + req.productCode());
            }
            p = new SalesPriceBook();
        }
        p.setDeptCode(req.deptCode().trim());
        p.setProductType(req.productType().trim());
        p.setProductCode(req.productCode().trim());
        p.setProductName(req.productName().trim());
        p.setProductModel(req.productModel().trim());
        p.setUnit(StringUtils.hasText(req.unit()) ? req.unit().trim() : "台");
        p.setBaseQuantity(req.baseQuantity());
        p.setUnitPrice(req.unitPrice().setScale(2, RoundingMode.HALF_UP));
        p.setSpecDesc(req.specDesc());
        p.setEffective(req.effective() == null || req.effective());
        p.setRemark(req.remark());
        return priceBookRepository.save(p);
    }

    @Transactional
    public void deletePriceItem(Long id, String roleCode) {
        if (!PRICE_EDIT_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "当前角色无权删除价格本条目");
        }
        if (!priceBookRepository.existsById(id)) throw new BusinessException(404, "价格本条目不存在");
        priceBookRepository.deleteById(id);
    }

    /**
     * 为4.2.4菜单式报价提供对应部门的可勾选产品目录（自动合并库存量与呆滞标记）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getQuoteCatalog(String deptCode) {
        String dept = StringUtils.hasText(deptCode) ? deptCode : "销售处";
        List<SalesPriceBook> prices = priceBookRepository.findByDeptCodeOrderByProductTypeAscIdAsc(dept);
        Map<String, InvStock> stockByModel = new HashMap<>();
        for (InvStock s : stockRepository.findAll()) {
            stockByModel.putIfAbsent(s.getModel(), s);
        }

        List<Map<String, Object>> catalog = new ArrayList<>();
        for (SalesPriceBook p : prices) {
            if (!Boolean.TRUE.equals(p.getEffective())) continue;
            InvStock st = stockByModel.get(p.getProductModel());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("productCode", p.getProductCode());
            m.put("productType", p.getProductType());
            m.put("productName", p.getProductName());
            m.put("productModel", p.getProductModel());
            m.put("unitPrice", p.getUnitPrice());
            m.put("partStock", st != null ? st.getStockQty() : 20);
            m.put("inventoryQty", st != null ? Math.max(0, st.getStockQty() - st.getReservedQty()) : 12);
            m.put("stagnant", false);
            catalog.add(m);
        }
        // 同时将当前可用或已锁定的呆滞品纳入菜单末尾（标注是否呆滞=true）
        for (StagnantItemStub dz : stagnantRepository.findAll()) {
            if ("USED".equals(dz.getStatus())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("productCode", dz.getDrawingNo());
            m.put("productType", dz.getProductCategory());
            m.put("productName", dz.getName());
            m.put("productModel", dz.getModel());
            m.put("unitPrice", dz.getStagnantPrice());
            m.put("partStock", dz.getQty());
            m.put("inventoryQty", dz.getQty());
            m.put("stagnant", true);
            catalog.add(m);
        }
        return catalog;
    }

    // ==================== 4.2.4 销售报价管理 ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listQuotes(String keyword) {
        List<SalesQuote> list = quoteRepository.findAllByOrderByQuoteDateDescIdDesc();
        if (StringUtils.hasText(keyword)) {
            String lk = keyword.trim().toLowerCase();
            list = list.stream().filter(q ->
                    q.getQuoteNo().toLowerCase().contains(lk)
                            || q.getQuoteName().toLowerCase().contains(lk)
                            || q.getCustomerName().toLowerCase().contains(lk)
                            || q.getProjectName().toLowerCase().contains(lk)
            ).toList();
        }
        return list.stream().map(this::toQuoteDto).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getQuoteDetail(Long id) {
        SalesQuote q = quoteRepository.findById(id).orElseThrow(() -> new BusinessException(404, "报价单不存在"));
        return toQuoteDto(q);
    }

    @Transactional
    public Map<String, Object> saveQuote(Long id, SalesDtos.QuoteSaveRequest req, String operatorName) {
        SalesQuote q;
        if (id != null) {
            q = quoteRepository.findById(id).orElseThrow(() -> new BusinessException(404, "报价单不存在"));
        } else {
            q = new SalesQuote();
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            long seq = quoteRepository.count() + 1;
            String quoteNo;
            do {
                quoteNo = "BJ-" + ts + "-" + seq++;
            } while (quoteRepository.existsByQuoteNo(quoteNo));
            q.setQuoteNo(quoteNo);
            q.setCreatorName(operatorName);
        }
        q.setOppId(req.oppId());
        q.setOppNo(req.oppNo());
        q.setCustomerId(req.customerId());
        q.setCustomerName(req.customerName().trim());
        q.setProjectName(req.projectName().trim());
        q.setQuoteName(req.quoteName().trim());
        q.setQuoteType(StringUtils.hasText(req.quoteType()) ? req.quoteType() : "初次报价");
        q.setDeptCode(req.deptCode().trim());
        q.setTaxRate(req.taxRate().setScale(2, RoundingMode.HALF_UP));
        q.setQuoteDate(req.quoteDate() != null ? req.quoteDate() : LocalDate.now());
        q.setRemark(req.remark());

        q.getItems().clear();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (SalesDtos.QuoteItemInput in : req.items()) {
            SalesQuoteItem item = new SalesQuoteItem();
            item.setQuote(q);
            item.setProductCode(in.productCode());
            item.setProductName(in.productName().trim());
            item.setProductModel(in.productModel());
            item.setPartStock(in.partStock() != null ? in.partStock() : 0);
            item.setInventoryQty(in.inventoryQty() != null ? in.inventoryQty() : 0);
            item.setQuantity(in.quantity());
            BigDecimal price = in.unitPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(in.quantity())).setScale(2, RoundingMode.HALF_UP);
            item.setUnitPrice(price);
            item.setLineTotal(lineTotal);
            item.setStagnant(Boolean.TRUE.equals(in.stagnant()));
            q.getItems().add(item);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal taxFactor = BigDecimal.ONE.add(q.getTaxRate().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        q.setSubtotalAmount(subtotal.setScale(2, RoundingMode.HALF_UP));
        q.setTotalAmount(subtotal.multiply(taxFactor).setScale(2, RoundingMode.HALF_UP));

        q.getCompetitors().clear();
        if (req.competitors() != null) {
            for (SalesDtos.QuoteCompetitorInput c : req.competitors()) {
                SalesQuoteCompetitor comp = new SalesQuoteCompetitor();
                comp.setQuote(q);
                comp.setCompetitorName(c.competitorName().trim());
                comp.setCompetitorPrice(c.competitorPrice().setScale(2, RoundingMode.HALF_UP));
                comp.setRemark(c.remark());
                q.getCompetitors().add(comp);
            }
        }

        q = quoteRepository.save(q);
        return toQuoteDto(q);
    }

    @Transactional
    public void deleteQuote(Long id) {
        if (!quoteRepository.existsById(id)) throw new BusinessException(404, "报价单不存在");
        quoteRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public byte[] exportQuoteCsv(Long id) {
        SalesQuote q = quoteRepository.findById(id).orElseThrow(() -> new BusinessException(404, "报价单不存在"));
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("重庆水泵厂有限责任公司销售报价单\n");
        sb.append("报价编号,").append(q.getQuoteNo()).append(",报价日期,").append(q.getQuoteDate()).append('\n');
        sb.append("报价客户,").append(q.getCustomerName()).append(",项目名称,").append(q.getProjectName()).append('\n');
        sb.append("报价部门,").append(q.getDeptCode()).append(",税率(%),").append(q.getTaxRate()).append('\n');
        sb.append("\n序号,产品编码,产品名称,型号,数量,单价(元),总价(元),是否呆滞\n");
        int idx = 1;
        for (SalesQuoteItem it : q.getItems()) {
            sb.append(idx++).append(',')
                    .append(it.getProductCode() != null ? it.getProductCode() : "").append(',')
                    .append(it.getProductName()).append(',')
                    .append(it.getProductModel() != null ? it.getProductModel() : "").append(',')
                    .append(it.getQuantity()).append(',')
                    .append(it.getUnitPrice()).append(',')
                    .append(it.getLineTotal()).append(',')
                    .append(Boolean.TRUE.equals(it.getStagnant()) ? "是(降库)" : "否").append('\n');
        }
        sb.append("\n未税合计(元),").append(q.getSubtotalAmount()).append(",含税报价总额(元),").append(q.getTotalAmount()).append('\n');
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private Map<String, Object> toQuoteDto(SalesQuote q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", q.getId());
        m.put("quoteNo", q.getQuoteNo());
        m.put("oppId", q.getOppId());
        m.put("oppNo", q.getOppNo());
        m.put("customerId", q.getCustomerId());
        m.put("customerName", q.getCustomerName());
        m.put("projectName", q.getProjectName());
        m.put("quoteName", q.getQuoteName());
        m.put("quoteType", q.getQuoteType());
        m.put("deptCode", q.getDeptCode());
        m.put("taxRate", q.getTaxRate());
        m.put("subtotalAmount", q.getSubtotalAmount());
        m.put("totalAmount", q.getTotalAmount());
        m.put("quoteDate", q.getQuoteDate());
        m.put("creatorName", q.getCreatorName());
        m.put("remark", q.getRemark());
        m.put("items", q.getItems().stream().map(it -> {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", it.getId());
            im.put("productCode", it.getProductCode());
            im.put("productName", it.getProductName());
            im.put("productModel", it.getProductModel());
            im.put("partStock", it.getPartStock());
            im.put("inventoryQty", it.getInventoryQty());
            im.put("quantity", it.getQuantity());
            im.put("unitPrice", it.getUnitPrice());
            im.put("lineTotal", it.getLineTotal());
            im.put("stagnant", it.getStagnant());
            return im;
        }).toList());
        m.put("competitors", q.getCompetitors().stream().map(c -> {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", c.getId());
            cm.put("competitorName", c.getCompetitorName());
            cm.put("competitorPrice", c.getCompetitorPrice());
            cm.put("remark", c.getRemark());
            return cm;
        }).toList());
        return m;
    }
}
