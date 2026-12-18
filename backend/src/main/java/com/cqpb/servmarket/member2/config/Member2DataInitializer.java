package com.cqpb.servmarket.member2.config;

import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.*;
import com.cqpb.servmarket.member2.repository.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class Member2DataInitializer {

    private final BaseCustomerRepository customerRepository;
    private final SalesPriceBookRepository priceBookRepository;
    private final SalesVisitRepository visitRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final SalesOppAreaRelRepository areaRelRepository;
    private final SalesOppAssigneeRepository assigneeRepository;
    private final SalesOppTrackRepository trackRepository;
    private final InvStockRepository stockRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final SalesQuoteRepository quoteRepository;
    private final SalesBidRepository bidRepository;

    public Member2DataInitializer(BaseCustomerRepository customerRepository,
                                  SalesPriceBookRepository priceBookRepository,
                                  SalesVisitRepository visitRepository,
                                  SalesOpportunityStubRepository oppRepository,
                                  SalesOppAreaRelRepository areaRelRepository,
                                  SalesOppAssigneeRepository assigneeRepository,
                                  SalesOppTrackRepository trackRepository,
                                  InvStockRepository stockRepository,
                                  StagnantItemStubRepository stagnantRepository,
                                  SalesQuoteRepository quoteRepository,
                                  SalesBidRepository bidRepository) {
        this.customerRepository = customerRepository;
        this.priceBookRepository = priceBookRepository;
        this.visitRepository = visitRepository;
        this.oppRepository = oppRepository;
        this.areaRelRepository = areaRelRepository;
        this.assigneeRepository = assigneeRepository;
        this.trackRepository = trackRepository;
        this.stockRepository = stockRepository;
        this.stagnantRepository = stagnantRepository;
        this.quoteRepository = quoteRepository;
        this.bidRepository = bidRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedMember2Data() {
        if (priceBookRepository.count() > 0) {
            return;
        }
        seedPriceBook();
        seedStockAndStagnant();
        seedVisitsAndOpportunities();
        seedQuotesAndBids();
    }

    private void seedPriceBook() {
        // 同一型号在不同部门（销售处/成套处/外贸处）独立定价，凸显4.4核心规则
        addPrice("销售处", "单泵", "SB-DG155", "高压锅炉给水泵", "DG155-67x9", "台", 1, "680000.00", "流量155m³/h 扬程603m 材质2Cr13");
        addPrice("成套处", "单泵", "SB-DG155", "高压锅炉给水泵", "DG155-67x9", "台", 1, "655000.00", "成套总包内部配套价");
        addPrice("外贸处", "单泵", "SB-DG155", "高压锅炉给水泵(API出口版)", "DG155-67x9", "台", 1, "745000.00", "含API610检验与海运包装");

        addPrice("销售处", "单泵", "SB-D280", "冶金高压除鳞离心泵", "D280-95x6", "台", 1, "960000.00", "出口压力18MPa 高耐磨双相钢");
        addPrice("销售处", "单泵", "SB-ZA125", "API610化工流程泵", "ZA125-315", "台", 1, "290000.00", "耐强腐蚀石化流程泵");
        addPrice("外贸处", "单泵", "SB-ZA125", "API610化工流程泵(出口型)", "ZA125-315", "台", 1, "328000.00", "符合ASME B73.1标准");

        addPrice("成套处", "成套设备", "CT-HD300", "核二级电动辅助给水泵组", "HD-300/140", "套", 1, "1100000.00", "含变频控制柜、底座与联轴器");
        addPrice("成套处", "成套设备", "CT-3ZB160", "海上平台三柱塞注水泵撬", "3ZB-160/32", "撬", 1, "1180000.00", "整体防爆撬装成套");
        addPrice("外贸处", "成套设备", "CT-3ZB160", "海上平台三柱塞注水泵撬(外贸)", "3ZB-160/32", "撬", 1, "1260000.00", "含DNV船级社认证");
        addPrice("销售处", "成套设备", "CT-DG85", "余热发电节能给水泵组", "DG85-80x8", "套", 1, "400000.00", "高效率节能型成套泵组");

        addPrice("销售处", "备品备件", "PJ-ZD250", "多级泵耐高温转子总成", "ZD250-100", "套", 1, "245000.00", "含平衡盘、叶轮与泵轴");
        addPrice("成套处", "备品备件", "PJ-MF140", "双端面集装式机械密封", "MF-140A", "套", 1, "112000.00", "碳化硅动静环/氟橡胶密封");
        addPrice("外贸处", "备品备件", "PJ-MF140", "双端面集装式机械密封(出口)", "MF-140A", "套", 1, "128000.00", "含国际备件防潮箱");
    }

    private void addPrice(String dept, String type, String code, String name, String model,
                          String unit, int qty, String price, String spec) {
        SalesPriceBook p = new SalesPriceBook();
        p.setDeptCode(dept);
        p.setProductType(type);
        p.setProductCode(code);
        p.setProductName(name);
        p.setProductModel(model);
        p.setUnit(unit);
        p.setBaseQuantity(qty);
        p.setUnitPrice(new BigDecimal(price));
        p.setSpecDesc(spec);
        p.setEffective(true);
        priceBookRepository.save(p);
    }

    private void seedStockAndStagnant() {
        // 4.2.3 成品与零件库存
        addStock("KC-2026-01", "TG-DG155-01", "高压锅炉给水泵", "DG155-67x9", "成品", "一车间成品库", 6, 2, "台", 15);
        addStock("KC-2026-02", "TG-D280-02", "冶金高压除鳞离心泵", "D280-95x6", "成品", "一车间成品库", 3, 1, "台", 25);
        addStock("KC-2026-03", "TG-ZA125-03", "API610化工流程泵", "ZA125-315", "成品", "二车间成品库", 14, 4, "台", 7);
        addStock("KC-2026-04", "TG-HD300-04", "核二级电动辅助给水泵组", "HD-300/140", "成品", "核电专库", 2, 1, "套", 45);
        addStock("KC-2026-05", "TG-ZD250-05", "耐高温泵轴与转子组件", "ZD250-100", "零件", "备件中心库", 18, 3, "套", 5);
        addStock("KC-2026-06", "TG-MF140-06", "双端面集装式机械密封", "MF-140A", "零件", "备件中心库", 42, 6, "套", 3);
        addStock("KC-2026-07", "TG-3ZB160-07", "高压柱塞阀箱体(2205)", "3ZB-160/32", "零件", "重型毛坯库", 9, 2, "件", 12);

        // 为已存在的4条呆滞品补全7项泵类技术参数
        for (StagnantItemStub st : stagnantRepository.findAll()) {
            switch (st.getDrawingNo()) {
                case "DZ-2024-088" -> fillParams(st, "250", "315", "180", "520", "2Cr13不锈钢", "0.8", "6.4", "268000.00");
                case "DZ-2025-019" -> fillParams(st, "180", "450", "180", "560", "ZG2Cr13", "0.6", "14.5", "540000.00");
                case "DZ-2025-042" -> fillParams(st, "120", "280", "120", "480", "双相不锈钢2205", "1.0", "25.0", "460000.00");
                case "DZ-2025-067" -> fillParams(st, "140", "110", "95", "220", "碳化硅/氟橡胶", "0.4", "4.2", "118000.00");
            }
            stagnantRepository.save(st);
        }

        // 新增4条处于 AVAILABLE（可检索降库）的呆滞产品，方便现场演示7参数筛选与并发乐观锁降库
        addAvailableStagnant("DZ-2025-101", "高压锅炉多级给水泵(呆滞替代)", "DG150-65x8", "单体设备", "ZG2Cr13", 3, 412,
                "150", "355", "150", "520", "316L不锈钢滤网", "0.7", "6.8", "620000.00", "495000.00");
        addAvailableStagnant("DZ-2025-102", "石化耐蚀流程离心泵(呆滞替代)", "ZA100-315B", "单体设备", "316L不锈钢", 4, 338,
                "100", "132", "125", "145", "哈氏合金C276", "0.5", "3.6", "240000.00", "178000.00");
        addAvailableStagnant("DZ-2025-103", "冶金除鳞高压往复泵撬(呆滞替代)", "3ZB-200/20", "设备成套", "双相钢2507", 1, 290,
                "200", "630", "200", "680", "双相钢2507滤芯", "0.9", "20.0", "920000.00", "735000.00");
        addAvailableStagnant("DZ-2025-104", "高压泵叶轮平衡盘备件组(呆滞)", "YL-DG155-A", "备品备件", "2Cr13马氏体", 6, 265,
                "155", "220", "160", "420", "2Cr13不锈钢", "0.6", "8.5", "135000.00", "89000.00");
    }

    private void addStock(String code, String draw, String name, String model, String cat,
                          String wh, int qty, int reserved, String unit, int deliveryDays) {
        InvStock s = new InvStock();
        s.setItemCode(code);
        s.setDrawingNo(draw);
        s.setItemName(name);
        s.setModel(model);
        s.setItemCategory(cat);
        s.setWarehouse(wh);
        s.setStockQty(qty);
        s.setReservedQty(reserved);
        s.setUnit(unit);
        s.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDays));
        s.setRemark("ERP库存同步正常");
        stockRepository.save(s);
    }

    private void fillParams(StagnantItemStub st, String cal, String pwr, String flow, String head,
                            String filter, String inP, String outP, String orig) {
        st.setCaliber(new BigDecimal(cal));
        st.setMotorPower(new BigDecimal(pwr));
        st.setFlowRate(new BigDecimal(flow));
        st.setHeadLift(new BigDecimal(head));
        st.setFilterMaterial(filter);
        st.setInletPressure(new BigDecimal(inP));
        st.setOutletPressure(new BigDecimal(outP));
        st.setOriginalPrice(new BigDecimal(orig));
        if (st.getLockedBy() == null && "LOCKED".equals(st.getStatus())) {
            st.setLockedBy("sales_clerk");
            st.setLockedTime(LocalDateTime.now().minusDays(4));
        }
    }

    private void addAvailableStagnant(String draw, String name, String model, String cat, String mat, int qty, int age,
                                      String cal, String pwr, String flow, String head, String filter,
                                      String inP, String outP, String orig, String stagPrice) {
        StagnantItemStub s = new StagnantItemStub();
        s.setDrawingNo(draw);
        s.setName(name);
        s.setModel(model);
        s.setProductCategory(cat);
        s.setMaterial(mat);
        s.setQty(qty);
        s.setStockAgeDays(age);
        s.setCaliber(new BigDecimal(cal));
        s.setMotorPower(new BigDecimal(pwr));
        s.setFlowRate(new BigDecimal(flow));
        s.setHeadLift(new BigDecimal(head));
        s.setFilterMaterial(filter);
        s.setInletPressure(new BigDecimal(inP));
        s.setOutletPressure(new BigDecimal(outP));
        s.setOriginalPrice(new BigDecimal(orig));
        s.setStagnantPrice(new BigDecimal(stagPrice));
        s.setStatus("AVAILABLE");
        stagnantRepository.save(s);
    }

    private void seedVisitsAndOpportunities() {
        List<BaseCustomer> customers = customerRepository.findAll();
        if (customers.size() >= 4) {
            addVisit("LF-20261118-1", customers.get(0), "已转商机", LocalDate.now().minusDays(22), "李明远", "销售处", "川维化工设备处带队考察高压给水泵试验台，洽谈二期扩容改造需求");
            addVisit("LF-20261128-2", customers.get(1), "已接待", LocalDate.now().minusDays(14), "周志强", "成套处", "华东核电总包技术团队来厂进行3号机组辅助给水泵技术澄清");
            addVisit("LF-20261205-3", customers.get(2), "已接待", LocalDate.now().minusDays(8), "刘晓梅", "销售处", "京唐能源动力厂来访核查高压除鳞泵呆滞替代方案与交货期");
            addVisit("LF-20261212-4", customers.get(3), "计划中", LocalDate.now().plusDays(3), "王建军", "外贸处", "中海油南海项目业主拟来厂见证三柱塞注水泵撬出厂水压试验");
        }

        // 为已有6条机会补齐原片区关系、跟踪员工与跟踪记录
        for (SalesOpportunityStub o : oppRepository.findAll()) {
            o.setStage("CLOSED".equals(o.getStatus()) ? "已签合同" : "WON".equals(o.getStatus()) ? "待签合同" : "方案报价");
            o.setIndustry(o.getAreaName().contains("华东") ? "电力核电" : o.getAreaName().contains("华南") ? "海洋油气" : "石油化工");
            o.setOppDate(LocalDate.now().minusDays(35));
            o.setLeadSource("客户来访");
            o.setOwnerName("李明远");
            oppRepository.save(o);

            if (!areaRelRepository.existsByOppIdAndAreaName(o.getId(), o.getAreaName())) {
                SalesOppAreaRel origin = new SalesOppAreaRel();
                origin.setOppId(o.getId());
                origin.setAreaName(o.getAreaName());
                origin.setOriginArea(true);
                origin.setSharedBy("李明远");
                areaRelRepository.save(origin);
            }
            if ("OPP-2026-016".equals(o.getOppNo())) {
                // 演示跨片区传递（华东片区传递共享至西南片区）
                SalesOppAreaRel shared = new SalesOppAreaRel();
                shared.setOppId(o.getId());
                shared.setAreaName("西南片区");
                shared.setOriginArea(false);
                shared.setSharedBy("周志强");
                areaRelRepository.save(shared);

                addAssignee(o.getId(), "sales_clerk", "刘晓梅", "西南片区", "周志强");
                addAssignee(o.getId(), "area_mgr2", "周志强", "华东片区", "王建军");
                addTrack(o.getId(), "首轮工况参数对接与API610选型确认", "周志强", LocalDate.now().minusDays(12),
                        "已取得芳烃装置介质腐蚀参数与进出口压力曲线，建议推荐ZA125-315及2台呆滞替代方案。");
                addTrack(o.getId(), "跨片区联合报价澄清会", "刘晓梅", LocalDate.now().minusDays(4),
                        "西南与华东两片区联合核价，客户重点关注交货周期与双端面机封质保条款。");
            }
        }

        // 新增2条新机会：1条草稿态（含临时客户名，演示4.2.2.1草稿可编辑/提交锁定），1条已提交待分配
        SalesOpportunityStub draft = new SalesOpportunityStub();
        draft.setOppNo("OPP-2026-017");
        draft.setOppName("鄂尔多斯煤化工高压输水泵初接线索");
        draft.setProjectName("内蒙古某煤化工园区新建循环高压泵站");
        draft.setCustomerId(null);
        draft.setCustomerName("鄂尔多斯某新材料有限公司(临时客户)");
        draft.setTempCustomer(true);
        draft.setStage("初步接触");
        draft.setIndustry("煤化工");
        draft.setAreaName("华北片区");
        draft.setBudgetAmount(new BigDecimal("1560000.00"));
        draft.setOppDate(LocalDate.now().minusDays(2));
        draft.setLeadSource("行业展会");
        draft.setOwnerName("刘晓梅");
        draft.setStatus("DRAFT");
        draft.setRemark("客户主体尚在工商核名中，暂用临时客户名登记，签约前转为正式客户");
        draft = oppRepository.save(draft);
        SalesOppAreaRel r1 = new SalesOppAreaRel();
        r1.setOppId(draft.getId());
        r1.setAreaName("华北片区");
        r1.setOriginArea(true);
        r1.setSharedBy("刘晓梅");
        areaRelRepository.save(r1);

        SalesOpportunityStub submitted = new SalesOpportunityStub();
        submitted.setOppNo("OPP-2026-018");
        submitted.setOppName("云南磷化工耐腐多级泵更新项目");
        submitted.setProjectName("昆阳磷化工高压洗涤泵组替换");
        submitted.setCustomerId(customers.isEmpty() ? null : customers.get(0).getId());
        submitted.setCustomerName(customers.isEmpty() ? "云南云天化磷业有限公司" : customers.get(0).getCustomerName());
        submitted.setTempCustomer(false);
        submitted.setStage("需求确认");
        submitted.setIndustry("精细化工");
        submitted.setAreaName("西南片区");
        submitted.setBudgetAmount(new BigDecimal("1120000.00"));
        submitted.setOppDate(LocalDate.now().minusDays(5));
        submitted.setLeadSource("老客户复购");
        submitted.setOwnerName("刘晓梅");
        submitted.setStatus("SUBMITTED");
        submitted = oppRepository.save(submitted);
        SalesOppAreaRel r2 = new SalesOppAreaRel();
        r2.setOppId(submitted.getId());
        r2.setAreaName("西南片区");
        r2.setOriginArea(true);
        r2.setSharedBy("刘晓梅");
        areaRelRepository.save(r2);
    }

    private void addVisit(String no, BaseCustomer c, String status, LocalDate date,
                          String liaison, String dept, String matter) {
        SalesVisit v = new SalesVisit();
        v.setVisitNo(no);
        v.setCustomerId(c.getId());
        v.setCustomerName(c.getCustomerName());
        v.setAreaName(c.getAreaName());
        v.setIndustry(c.getIndustry());
        v.setAddress(c.getAddress());
        v.setRegion(c.getAreaName());
        v.setStatus(status);
        v.setVisitDate(date);
        v.setLiaisonName(liaison);
        v.setLiaisonDept(dept);
        v.setVisitMatter(matter);
        visitRepository.save(v);
    }

    private void addAssignee(Long oppId, String user, String realName, String area, String by) {
        if (assigneeRepository.existsByOppIdAndUsername(oppId, user)) return;
        SalesOppAssignee a = new SalesOppAssignee();
        a.setOppId(oppId);
        a.setUsername(user);
        a.setRealName(realName);
        a.setAreaName(area);
        a.setAssignedBy(by);
        assigneeRepository.save(a);
    }

    private void addTrack(Long oppId, String matter, String visitor, LocalDate date, String desc) {
        SalesOppTrack t = new SalesOppTrack();
        t.setOppId(oppId);
        t.setMatter(matter);
        t.setVisitor(visitor);
        t.setVisitTime(date);
        t.setDetailDesc(desc);
        t.setRecorderName(visitor);
        trackRepository.save(t);
    }

    private void seedQuotesAndBids() {
        SalesOpportunityStub o16 = oppRepository.findByOppNo("OPP-2026-016").orElse(null);
        SalesOpportunityStub o18 = oppRepository.findByOppNo("OPP-2026-018").orElse(null);
        SalesOpportunityStub o12 = oppRepository.findByOppNo("OPP-2026-012").orElse(null);

        if (o16 != null) {
            SalesQuote q1 = new SalesQuote();
            q1.setQuoteNo("BJ-20261208-1");
            q1.setOppId(o16.getId());
            q1.setOppNo(o16.getOppNo());
            q1.setCustomerId(o16.getCustomerId());
            q1.setCustomerName(o16.getCustomerName());
            q1.setProjectName(o16.getProjectName());
            q1.setQuoteName("长三角芳烃流程泵初次方案报价");
            q1.setQuoteType("初次报价");
            q1.setDeptCode("销售处");
            q1.setTaxRate(new BigDecimal("13.00"));
            q1.setQuoteDate(LocalDate.now().minusDays(6));
            q1.setCreatorName("刘晓梅");
            q1.setRemark("搭配2套呆滞替代流程泵，交货期缩短40%");

            SalesQuoteItem i1 = new SalesQuoteItem();
            i1.setQuote(q1);
            i1.setProductCode("SB-ZA125");
            i1.setProductName("API610化工流程泵");
            i1.setProductModel("ZA125-315");
            i1.setPartStock(14);
            i1.setInventoryQty(10);
            i1.setQuantity(4);
            i1.setUnitPrice(new BigDecimal("290000.00"));
            i1.setLineTotal(new BigDecimal("1160000.00"));
            i1.setStagnant(false);
            q1.getItems().add(i1);

            SalesQuoteItem i2 = new SalesQuoteItem();
            i2.setQuote(q1);
            i2.setProductCode("DZ-2025-102");
            i2.setProductName("石化耐蚀流程离心泵(呆滞替代)");
            i2.setProductModel("ZA100-315B");
            i2.setPartStock(4);
            i2.setInventoryQty(4);
            i2.setQuantity(2);
            i2.setUnitPrice(new BigDecimal("178000.00"));
            i2.setLineTotal(new BigDecimal("356000.00"));
            i2.setStagnant(true);
            q1.getItems().add(i2);

            q1.setSubtotalAmount(new BigDecimal("1516000.00"));
            q1.setTotalAmount(new BigDecimal("1713080.00"));

            SalesQuoteCompetitor comp1 = new SalesQuoteCompetitor();
            comp1.setQuote(q1);
            comp1.setCompetitorName("上海凯泉泵业集团");
            comp1.setCompetitorPrice(new BigDecimal("1820000.00"));
            comp1.setRemark("交期90天，无现成替代备机");
            q1.getCompetitors().add(comp1);

            SalesQuoteCompetitor comp2 = new SalesQuoteCompetitor();
            comp2.setQuote(q1);
            comp2.setCompetitorName("沈阳鼓风机集团水泵公司");
            comp2.setCompetitorPrice(new BigDecimal("1765000.00"));
            comp2.setRemark("报价略高，质保12个月");
            q1.getCompetitors().add(comp2);

            quoteRepository.save(q1);
        }

        // 4.2.6 预置多状态投标记录（含待审批、已审批可总结、已中标归档）
        if (o16 != null) {
            SalesBid b1 = new SalesBid();
            b1.setBidNo("TB-2026-001");
            b1.setBidName("长三角芳烃装置耐腐蚀流程泵公开招标");
            b1.setBidType("公开招标");
            b1.setOppId(o16.getId());
            b1.setOppNo(o16.getOppNo());
            b1.setCustomerId(o16.getCustomerId());
            b1.setCustomerName(o16.getCustomerName());
            b1.setProjectName(o16.getProjectName());
            b1.setBidTime(LocalDate.now().plusDays(10));
            b1.setBidPrice(new BigDecimal("1713080.00"));
            b1.setTechPlanFileName("长三角芳烃泵组技术响应方案_v2.pdf");
            b1.setQuoteFileName("BJ-20261208-1_含税商务报价单.pdf");
            b1.setApprovalStatus("PENDING");
            b1.setBidResult("NONE");
            b1.setCreatorName("刘晓梅");
            bidRepository.save(b1);
        }

        if (o18 != null) {
            SalesBid b2 = new SalesBid();
            b2.setBidNo("TB-2026-002");
            b2.setBidName("昆阳磷化工高压洗涤泵组邀请招标");
            b2.setBidType("邀请招标");
            b2.setOppId(o18.getId());
            b2.setOppNo(o18.getOppNo());
            b2.setCustomerId(o18.getCustomerId());
            b2.setCustomerName(o18.getCustomerName());
            b2.setProjectName(o18.getProjectName());
            b2.setBidTime(LocalDate.now().plusDays(4));
            b2.setBidPrice(new BigDecimal("1085000.00"));
            b2.setTechPlanFileName("昆阳磷化工耐腐多级泵技术标书.pdf");
            b2.setQuoteFileName("昆阳项目商务报价表.xlsx");
            b2.setApprovalStatus("APPROVED");
            b2.setApproverName("张国华");
            b2.setApproveOpinion("技术响应充分、报价毛利合理，同意作为正式标书投递");
            b2.setApproveTime(LocalDateTime.now().minusDays(2));
            b2.setBidResult("NONE");
            b2.setCreatorName("李明远");
            bidRepository.save(b2);
        }

        if (o12 != null) {
            SalesBid b3 = new SalesBid();
            b3.setBidNo("TB-2026-003");
            b3.setBidName("华东核电3号机组辅泵标段投标");
            b3.setBidType("公开招标");
            b3.setOppId(o12.getId());
            b3.setOppNo(o12.getOppNo());
            b3.setCustomerId(o12.getCustomerId());
            b3.setCustomerName(o12.getCustomerName());
            b3.setProjectName(o12.getProjectName());
            b3.setBidTime(LocalDate.now().minusMonths(2));
            b3.setBidPrice(new BigDecimal("3300000.00"));
            b3.setTechPlanFileName("华东核电核二级辅泵技术标.pdf");
            b3.setQuoteFileName("华东核电商务报价终稿.pdf");
            b3.setApprovalStatus("APPROVED");
            b3.setApproverName("张国华");
            b3.setApproveOpinion("核电重点标段，同意投标");
            b3.setApproveTime(LocalDateTime.now().minusMonths(2));
            b3.setBidResult("WON");
            b3.setSummaryText("凭借核二级资质与全生命周期4S服务承诺综合评分第一中标，已转交成员3起草正式合同CQPB-2026-002。");
            b3.setCreatorName("王建军");
            bidRepository.save(b3);
        }
    }
}
