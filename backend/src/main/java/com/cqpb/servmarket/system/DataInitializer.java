package com.cqpb.servmarket.system;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.entity.*;
import com.cqpb.servmarket.member3.repository.*;
import com.cqpb.servmarket.member3.service.ArService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final SysUserRepository userRepository;
    private final BaseCustomerRepository customerRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final ContractRepository contractRepository;
    private final ContractExecLogRepository execLogRepository;
    private final ArPlanRepository arPlanRepository;
    private final ArReceiptRepository arReceiptRepository;
    private final ArService arService;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SysUserRepository userRepository,
                           BaseCustomerRepository customerRepository,
                           SalesOpportunityStubRepository oppRepository,
                           StagnantItemStubRepository stagnantRepository,
                           ContractRepository contractRepository,
                           ContractExecLogRepository execLogRepository,
                           ArPlanRepository arPlanRepository,
                           ArReceiptRepository arReceiptRepository,
                           ArService arService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.oppRepository = oppRepository;
        this.stagnantRepository = stagnantRepository;
        this.contractRepository = contractRepository;
        this.execLogRepository = execLogRepository;
        this.arPlanRepository = arPlanRepository;
        this.arReceiptRepository = arReceiptRepository;
        this.arService = arService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        initUsers();
        BaseCustomer c1 = createCustomer("KH-2026-001", "中国石化重庆川维化工有限公司", "西南片区", "石油化工", "国企终端", "周建国", "重庆市长寿区晏家工业园", "023-68971102", "AAA", new BigDecimal("720000.00"));
        BaseCustomer c2 = createCustomer("KH-2026-002", "国家电投华东核电工程有限公司", "华东片区", "电力核电", "成套总包", "林致远", "上海市徐汇区田林路188号", "021-54098821", "AAA", new BigDecimal("1650000.00"));
        BaseCustomer c3 = createCustomer("KH-2026-003", "华北钢铁集团京唐能源动力厂", "华北片区", "冶金钢铁", "终端客户", "赵德明", "河北省唐山市曹妃甸工业区", "0315-8821045", "AA", new BigDecimal("960000.00"));
        BaseCustomer c4 = createCustomer("KH-2026-004", "中海油湛江海上油气开发中心", "华南片区", "海洋油气", "外贸合作", "陈海峰", "广东省湛江市坡头区南油大道", "0759-3902218", "AAA", new BigDecimal("960000.00"));
        BaseCustomer c5 = createCustomer("KH-2026-005", "四川西南水泥节能环保有限公司", "西南片区", "建材环保", "终端客户", "吴庆华", "四川省德阳市旌阳区工业大道", "0838-2561099", "A", new BigDecimal("420000.00"));

        SalesOpportunityStub o1 = createOpp("OPP-2026-011", "川维化工高压锅炉给水泵技改", "川维二期高压给水泵成套改造", c1.getId(), c1.getCustomerName(), "西南片区", new BigDecimal("1800000.00"), "CLOSED");
        SalesOpportunityStub o2 = createOpp("OPP-2026-012", "华东核电辅助给水多级离心泵标段", "华东核电3号机组辅泵采购", c2.getId(), c2.getCustomerName(), "华东片区", new BigDecimal("3300000.00"), "WON");
        SalesOpportunityStub o3 = createOpp("OPP-2026-013", "京唐钢厂高压除鳞泵组增容", "京唐热轧线除鳞系统扩容", c3.getId(), c3.getCustomerName(), "华北片区", new BigDecimal("960000.00"), "WON");
        SalesOpportunityStub o4 = createOpp("OPP-2026-014", "南海油田注水往复泵成套出口", "南海平台高压注水成套设备", c4.getId(), c4.getCustomerName(), "华南片区", new BigDecimal("2400000.00"), "CLOSED");
        SalesOpportunityStub o5 = createOpp("OPP-2026-015", "德阳余热发电锅炉给水泵替代", "德阳余热发电高压给水泵升级", c5.getId(), c5.getCustomerName(), "西南片区", new BigDecimal("1200000.00"), "WON");
        createOpp("OPP-2026-016", "长三角化工园区耐腐蚀流程泵招标", "长三角芳烃项目流程泵采购", c2.getId(), c2.getCustomerName(), "华东片区", new BigDecimal("2150000.00"), "TRACKING");

        // 预置成员2已降库锁定的呆滞库存品（供成员3新建合同时直接挑选）
        StagnantItemStub stUsed = createStagnant("DZ-2024-088", "耐高温泵轴总成(呆滞降库)", "ZD250-100", "备品备件", "2Cr13不锈钢", 310, new BigDecimal("220000.00"), "USED", "CQPB-2026-001");
        createStagnant("DZ-2025-019", "高压除鳞多级离心泵(呆滞降库)", "DG180-80x7", "单体设备", "ZG2Cr13", 245, new BigDecimal("460000.00"), "LOCKED", null);
        createStagnant("DZ-2025-042", "三柱塞高压往复泵头(呆滞降库)", "3ZB-120/25", "设备成套", "双相不锈钢2205", 218, new BigDecimal("385000.00"), "LOCKED", null);
        createStagnant("DZ-2025-067", "机械密封双端面备件包(呆滞降库)", "MF-140A", "备品备件", "碳化硅/氟橡胶", 195, new BigDecimal("95000.00"), "LOCKED", null);

        seedContractsAndAr(c1, c2, c3, c4, c5, o1, o2, o3, o4, o5, stUsed);
        arService.scanOverdueAndDueSoon();
    }

    private void initUsers() {
        createUser("admin", "系统管理员", "ADMIN", "信息中心", "全厂");
        createUser("area_mgr", "李明远", "AREA_MGR", "销售处", "西南片区");
        createUser("area_mgr2", "周志强", "AREA_MGR", "销售处", "华东片区");
        createUser("dept_mgr", "王建军", "DEPT_MGR", "成套处", "全厂");
        createUser("exec_lead", "张国华", "EXEC_LEAD", "公司领导层", "全厂");
        createUser("cfo", "陈淑芬", "CFO", "财务部", "全厂");
        createUser("sales_clerk", "刘晓梅", "SALES_CLERK", "销售处", "西南片区");
    }

    private void createUser(String username, String realName, String roleCode, String dept, String area) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode("123456"));
        u.setRealName(realName);
        u.setRoleCode(roleCode);
        u.setDeptName(dept);
        u.setAreaName(area);
        u.setPhone("13800138000");
        u.setEnabled(true);
        userRepository.save(u);
    }

    private BaseCustomer createCustomer(String code, String name, String area, String industry, String buyerType,
                                        String rep, String addr, String phone, String credit, BigDecimal debt) {
        BaseCustomer c = new BaseCustomer();
        c.setCustomerCode(code);
        c.setCustomerName(name);
        c.setAreaName(area);
        c.setIndustry(industry);
        c.setBuyerType(buyerType);
        c.setOrderRep(rep);
        c.setAddress(addr);
        c.setPhone(phone);
        c.setCreditLevel(credit);
        c.setDebtAmount(debt);
        return customerRepository.save(c);
    }

    private SalesOpportunityStub createOpp(String no, String name, String project, Long custId, String custName,
                                           String area, BigDecimal budget, String status) {
        SalesOpportunityStub o = new SalesOpportunityStub();
        o.setOppNo(no);
        o.setOppName(name);
        o.setProjectName(project);
        o.setCustomerId(custId);
        o.setCustomerName(custName);
        o.setAreaName(area);
        o.setBudgetAmount(budget);
        o.setStatus(status);
        return oppRepository.save(o);
    }

    private StagnantItemStub createStagnant(String drawingNo, String name, String model, String category,
                                            String material, int age, BigDecimal price, String status, String contractNo) {
        StagnantItemStub s = new StagnantItemStub();
        s.setDrawingNo(drawingNo);
        s.setName(name);
        s.setModel(model);
        s.setProductCategory(category);
        s.setMaterial(material);
        s.setStockAgeDays(age);
        s.setStagnantPrice(price);
        s.setStatus(status);
        s.setContractNo(contractNo);
        return stagnantRepository.save(s);
    }

    private void seedContractsAndAr(BaseCustomer c1, BaseCustomer c2, BaseCustomer c3, BaseCustomer c4, BaseCustomer c5,
                                    SalesOpportunityStub o1, SalesOpportunityStub o2, SalesOpportunityStub o3,
                                    SalesOpportunityStub o4, SalesOpportunityStub o5, StagnantItemStub stUsed) {
        // 合同1：已审结，含降库品 + 1笔逾期22天发货款
        Contract con1 = buildContract("CQPB-2026-001", "川维二期高压给水泵成套改造", o1.getId(), o1.getOppNo(),
                c1, "西南片区", "销售处", "刘晓梅", new BigDecimal("1800000.00"), new BigDecimal("1080000.00"),
                LocalDate.now().minusMonths(4), LocalDate.now().plusDays(25), "APPROVED", 5, 1);
        addItem(con1, "标准产品", "DG155-67x9", "单体设备", "多级离心泵", "高压锅炉给水泵", 2, new BigDecimal("680000.00"), false, null);
        addItem(con1, "降库产品", "ZD250-100", "备品备件", "呆滞替代转子", "耐高温泵轴总成(呆滞降库)", 2, new BigDecimal("220000.00"), true, stUsed.getId());
        addRatio(con1, "李明远", "西南片区", new BigDecimal("70.00"));
        addRatio(con1, "刘晓梅", "西南片区", new BigDecimal("30.00"));
        addFourNodes(con1, 1, true, 5, false);
        setProgress(con1, "已完成", "已完成", "已完成", "加工中", "未开始", "未发货", 70, "转子动平衡已通过检验，泵体精加工进行中");
        con1 = contractRepository.save(con1);
        saveExecLog(con1, "王建军", "设计:已完成 | 采购:已完成 | 生产:已完成 | 制造:加工中 | 装配:未开始 | 发货:未发货", 70, "转子动平衡已通过检验，泵体精加工进行中");

        saveArPlan("AR-CQPB-2026-001-1", con1, 1, "预付款(30%)", new BigDecimal("540000.00"), new BigDecimal("540000.00"), LocalDate.now().minusMonths(3), LocalDate.now().minusMonths(3), "PAID", "刘晓梅");
        saveArPlan("AR-CQPB-2026-001-2", con1, 2, "进度款(30%)", new BigDecimal("540000.00"), new BigDecimal("540000.00"), LocalDate.now().minusMonths(1), LocalDate.now().minusDays(28), "PAID", "刘晓梅");
        saveArPlan("AR-CQPB-2026-001-3", con1, 3, "发货款(30%)", new BigDecimal("540000.00"), BigDecimal.ZERO, LocalDate.now().minusDays(22), null, "OVERDUE", "刘晓梅");
        saveArPlan("AR-CQPB-2026-001-4", con1, 4, "质保金(10%)", new BigDecimal("180000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(6), null, "UNPAID", "刘晓梅");
        saveReceipt("RC-20260910-1", con1, LocalDate.now().minusMonths(3), new BigDecimal("540000.00"), "银行电汇", "刘晓梅", "第1期[预付款(30%)]核销¥540000.00(已结清)");
        saveReceipt("RC-20261112-2", con1, LocalDate.now().minusDays(28), new BigDecimal("540000.00"), "银行承兑汇票", "刘晓梅", "第2期[进度款(30%)]核销¥540000.00(已结清)");

        // 合同2：四级审批进行中（当前停在第3级公司领导）
        Contract con2 = buildContract("CQPB-2026-002", "华东核电3号机组辅泵采购", o2.getId(), o2.getOppNo(),
                c2, "华东片区", "成套处", "王建军", new BigDecimal("3300000.00"), new BigDecimal("1650000.00"),
                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(3), "PENDING", 3, 1);
        addItem(con2, "标准产品", "HD-300/140", "设备成套", "核电辅助给水成套", "核二级电动辅助给水泵组", 3, new BigDecimal("1100000.00"), false, null);
        addRatio(con2, "周志强", "华东片区", new BigDecimal("60.00"));
        addRatio(con2, "王建军", "华东片区", new BigDecimal("40.00"));
        addFourNodes(con2, 1, false, 3, false);
        setProgress(con2, "已完成", "采购中", "进行中", "未开始", "未开始", "未发货", 40, "核级铸件毛坯已下达外协采购订单");
        con2 = contractRepository.save(con2);
        saveExecLog(con2, "王建军", "设计:已完成 | 采购:采购中 | 生产:进行中 | 制造:未开始 | 装配:未开始 | 发货:未发货", 40, "核级铸件毛坯已下达外协采购订单");

        saveArPlan("AR-CQPB-2026-002-1", con2, 1, "首付款(50%)", new BigDecimal("1650000.00"), new BigDecimal("1650000.00"), LocalDate.now().minusDays(45), LocalDate.now().minusDays(42), "PAID", "王建军");
        saveArPlan("AR-CQPB-2026-002-2", con2, 2, "到货验收款(40%)", new BigDecimal("1320000.00"), BigDecimal.ZERO, LocalDate.now().plusDays(5), null, "UNPAID", "王建军");
        saveArPlan("AR-CQPB-2026-002-3", con2, 3, "质保金(10%)", new BigDecimal("330000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(12), null, "UNPAID", "王建军");
        saveReceipt("RC-20261028-3", con2, LocalDate.now().minusDays(42), new BigDecimal("1650000.00"), "银行电汇", "刘晓梅", "第1期[首付款(50%)]核销¥1650000.00(已结清)");

        // 合同3：外贸处已审结，装配中，含1笔逾期9天部分核销款
        Contract con3 = buildContract("CQPB-2026-003", "南海平台高压注水成套设备", o4.getId(), o4.getOppNo(),
                c4, "华南片区", "外贸处", "陈海峰", new BigDecimal("2400000.00"), new BigDecimal("1440000.00"),
                LocalDate.now().minusMonths(3), LocalDate.now().plusDays(18), "APPROVED", 5, 1);
        addItem(con3, "标准产品", "3ZB-160/32", "设备成套", "高压注水往复泵", "海上平台三柱塞注水泵撬", 2, new BigDecimal("1200000.00"), false, null);
        addRatio(con3, "李明远", "华南片区", new BigDecimal("60.00"));
        addRatio(con3, "王建军", "西南片区", new BigDecimal("40.00"));
        addFourNodes(con3, 1, true, 5, false);
        setProgress(con3, "已完成", "已完成", "已完成", "已完成", "装配中", "未发货", 90, "撬块总装与厂内水压试车准备就绪");
        con3 = contractRepository.save(con3);
        saveExecLog(con3, "陈海峰", "设计:已完成 | 采购:已完成 | 生产:已完成 | 制造:已完成 | 装配:装配中 | 发货:未发货", 90, "撬块总装与厂内水压试车准备就绪");

        saveArPlan("AR-CQPB-2026-003-1", con3, 1, "签约预付款(40%)", new BigDecimal("960000.00"), new BigDecimal("960000.00"), LocalDate.now().minusMonths(2), LocalDate.now().minusMonths(2), "PAID", "刘晓梅");
        saveArPlan("AR-CQPB-2026-003-2", con3, 2, "出厂试车款(40%)", new BigDecimal("960000.00"), new BigDecimal("480000.00"), LocalDate.now().minusDays(9), null, "OVERDUE", "刘晓梅");
        saveArPlan("AR-CQPB-2026-003-3", con3, 3, "终验质保款(20%)", new BigDecimal("480000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(5), null, "UNPAID", "刘晓梅");
        saveReceipt("RC-20261010-4", con3, LocalDate.now().minusMonths(2), new BigDecimal("960000.00"), "信用证", "刘晓梅", "第1期[签约预付款(40%)]核销¥960000.00(已结清)");
        saveReceipt("RC-20261125-5", con3, LocalDate.now().minusDays(16), new BigDecimal("480000.00"), "银行电汇", "刘晓梅", "第2期[出厂试车款(40%)]核销¥480000.00(部分核销)");

        // 合同4：草稿态，可直接演示“提交并动态配置四级审批节点”
        Contract con4 = buildContract("CQPB-2026-004", "京唐热轧线除鳞系统扩容", o3.getId(), o3.getOppNo(),
                c3, "华北片区", "销售处", "刘晓梅", new BigDecimal("960000.00"), BigDecimal.ZERO,
                LocalDate.now(), LocalDate.now().plusMonths(4), "DRAFT", 0, 0);
        addItem(con4, "标准产品", "D280-95x6", "单体设备", "高压除鳞泵", "冶金高压除鳞离心泵", 1, new BigDecimal("960000.00"), false, null);
        addRatio(con4, "刘晓梅", "华北片区", new BigDecimal("100.00"));
        setProgress(con4, "未开始", "未开始", "未开始", "未开始", "未开始", "未发货", 0, "草稿已拟定，等待提交四级审批");
        con4 = contractRepository.save(con4);

        saveArPlan("AR-CQPB-2026-004-1", con4, 1, "预付款(30%)", new BigDecimal("288000.00"), BigDecimal.ZERO, LocalDate.now().plusDays(15), null, "UNPAID", "刘晓梅");
        saveArPlan("AR-CQPB-2026-004-2", con4, 2, "发货验收款(70%)", new BigDecimal("672000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(4), null, "UNPAID", "刘晓梅");

        // 合同5：已审结且完全发货交付，展示全链路完成态与历史回款趋势
        Contract con5 = buildContract("CQPB-2026-005", "德阳余热发电高压给水泵升级", o5.getId(), o5.getOppNo(),
                c5, "西南片区", "成套处", "李明远", new BigDecimal("1200000.00"), new BigDecimal("780000.00"),
                LocalDate.now().minusMonths(5), LocalDate.now().minusDays(10), "APPROVED", 5, 1);
        addItem(con5, "标准产品", "DG85-80x8", "单体设备", "锅炉给水泵", "余热发电节能给水泵组", 3, new BigDecimal("400000.00"), false, null);
        addRatio(con5, "李明远", "西南片区", new BigDecimal("100.00"));
        addFourNodes(con5, 1, true, 5, false);
        setProgress(con5, "已完成", "已完成", "已完成", "已完成", "已完成", "已发货", 100, "整机试车合格并已完成发运交付");
        con5 = contractRepository.save(con5);
        saveExecLog(con5, "李明远", "设计:已完成 | 采购:已完成 | 生产:已完成 | 制造:已完成 | 装配:已完成 | 发货:已发货", 100, "整机试车合格并已完成发运交付");

        saveArPlan("AR-CQPB-2026-005-1", con5, 1, "预付款(35%)", new BigDecimal("420000.00"), new BigDecimal("420000.00"), LocalDate.now().minusMonths(4), LocalDate.now().minusMonths(4), "PAID", "李明远");
        saveArPlan("AR-CQPB-2026-005-2", con5, 2, "发货款(30%)", new BigDecimal("360000.00"), new BigDecimal("360000.00"), LocalDate.now().minusMonths(1), LocalDate.now().minusMonths(1), "PAID", "李明远");
        saveArPlan("AR-CQPB-2026-005-3", con5, 3, "调试验收款(35%)", new BigDecimal("420000.00"), BigDecimal.ZERO, LocalDate.now().minusDays(35), null, "OVERDUE", "李明远");
        saveReceipt("RC-20260815-6", con5, LocalDate.now().minusMonths(4), new BigDecimal("420000.00"), "银行电汇", "刘晓梅", "第1期[预付款(35%)]核销¥420000.00(已结清)");
        saveReceipt("RC-20261105-7", con5, LocalDate.now().minusMonths(1), new BigDecimal("360000.00"), "网银转账", "刘晓梅", "第2期[发货款(30%)]核销¥360000.00(已结清)");

        // 合同6：驳回态（展示第1轮财务总监驳回意见，支持修改后发起第2轮审批！）
        Contract con6 = buildContract("CQPB-2026-006", "长三角化工流程泵备用机组", null, "OPP-2026-016",
                c2, "华东片区", "外贸处", "周志强", new BigDecimal("1450000.00"), BigDecimal.ZERO,
                LocalDate.now().minusDays(14), LocalDate.now().plusMonths(3), "REJECTED", 0, 1);
        addItem(con6, "标准产品", "ZA125-315", "单体设备", "石化流程泵", "API610化工流程泵", 5, new BigDecimal("290000.00"), false, null);
        addRatio(con6, "周志强", "华东片区", new BigDecimal("100.00"));
        addFourNodes(con6, 1, false, 4, true);
        setProgress(con6, "未开始", "未开始", "未开始", "未开始", "未开始", "未发货", 0, "第1轮审批被财务总监驳回，需调整付款比例");
        con6 = contractRepository.save(con6);

        saveArPlan("AR-CQPB-2026-006-1", con6, 1, "预付款(20%)", new BigDecimal("290000.00"), BigDecimal.ZERO, LocalDate.now().plusDays(20), null, "UNPAID", "周志强");
        saveArPlan("AR-CQPB-2026-006-2", con6, 2, "发货款(80%)", new BigDecimal("1160000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(3), null, "UNPAID", "周志强");
    }

    private Contract buildContract(String no, String project, Long oppId, String oppNo, BaseCustomer cust, String area,
                                   String dept, String handler, BigDecimal total, BigDecimal paid,
                                   LocalDate signDate, LocalDate deliveryDate, String status, int level, int round) {
        Contract c = new Contract();
        c.setContractNo(no);
        c.setProjectName(project);
        c.setOppId(oppId);
        c.setOppNo(oppNo);
        c.setCustomerId(cust.getId());
        c.setCustomerName(cust.getCustomerName());
        c.setOrderRep(cust.getOrderRep());
        c.setOrderPhone(cust.getPhone());
        c.setOrderAddr(cust.getAddress());
        c.setOrderZip("400033");
        c.setAreaName(area);
        c.setHandlerDept(dept);
        c.setHandlerName(handler);
        c.setHandleDate(signDate);
        c.setTotalAmount(total);
        c.setPaidAmount(paid);
        c.setSignDate(signDate);
        c.setScheduleDate(signDate.plusDays(10));
        c.setDeliveryDate(deliveryDate);
        c.setDestStation(area + "工业专线站");
        c.setFreightPay("供方承担");
        c.setPayMethod("分阶段电汇/银行承兑汇票结算");
        c.setApprovalStatus(status);
        c.setCurrentLevel(level);
        c.setApprovalRound(round);
        return c;
    }

    private void addItem(Contract c, String itemType, String model, String cat, String subCat,
                         String name, int qty, BigDecimal price, boolean stagnant, Long stagnantId) {
        ContractItem item = new ContractItem();
        item.setContract(c);
        item.setItemType(itemType);
        item.setProductModel(model);
        item.setProductCategory(cat);
        item.setSubCategory(subCat);
        item.setProductName(name);
        item.setQuantity(qty);
        item.setUnitPrice(price);
        item.setStagnant(stagnant);
        item.setStagnantItemId(stagnantId);
        c.getItems().add(item);
    }

    private void addRatio(Contract c, String leader, String area, BigDecimal pct) {
        ContractPerfRatio r = new ContractPerfRatio();
        r.setContract(c);
        r.setLeaderName(leader);
        r.setAreaName(area);
        r.setRatioPercent(pct);
        c.getPerfRatios().add(r);
    }

    private void addFourNodes(Contract c, int round, boolean allApproved, int currentLevel, boolean rejectAtCurrent) {
        String[][] defs = {
                {"1", "片区负责人", "area_mgr", "李明远"},
                {"2", "部门负责人", "dept_mgr", "王建军"},
                {"3", "公司领导", "exec_lead", "张国华"},
                {"4", "财务总监", "cfo", "陈淑芬"}
        };
        for (String[] def : defs) {
            int lv = Integer.parseInt(def[0]);
            ContractApprovalNode n = new ContractApprovalNode();
            n.setContract(c);
            n.setRoundNo(round);
            n.setLevelOrder(lv);
            n.setLevelName(def[1]);
            n.setApproverUsername(def[2]);
            n.setApproverName(def[3]);
            if (allApproved || lv < currentLevel) {
                n.setStatus("APPROVED");
                n.setOpinion("条款、交期及毛利测算合规，同意通过");
                n.setApproveTime(LocalDateTime.now().minusDays(12L - lv));
            } else if (rejectAtCurrent && lv == currentLevel) {
                n.setStatus("REJECTED");
                n.setOpinion("预付款比例偏低（仅20%），请提高至30%以上再重提");
                n.setApproveTime(LocalDateTime.now().minusDays(3));
            } else {
                n.setStatus("WAITING");
            }
            c.getApprovalNodes().add(n);
        }
    }

    private void setProgress(Contract c, String d, String pu, String p, String m, String a, String ship, int pct, String note) {
        ContractExecProgress ep = new ContractExecProgress();
        ep.setContract(c);
        ep.setDesignStatus(d);
        ep.setPurchaseStatus(pu);
        ep.setProductionStatus(p);
        ep.setManufactureStatus(m);
        ep.setAssemblyStatus(a);
        ep.setShipStatus(ship);
        ep.setOverallPercent(pct);
        ep.setMilestoneNote(note);
        c.setExecProgress(ep);
    }

    private void saveExecLog(Contract c, String operator, String snapshot, int pct, String note) {
        ContractExecLog log = new ContractExecLog();
        log.setContractId(c.getId());
        log.setContractNo(c.getContractNo());
        log.setOperatorName(operator);
        log.setStageSnapshot(snapshot);
        log.setOverallPercent(pct);
        log.setMilestoneNote(note);
        execLogRepository.save(log);
    }

    private void saveArPlan(String arNo, Contract c, int stageNo, String stageName, BigDecimal dueAmt,
                            BigDecimal paidAmt, LocalDate dueDate, LocalDate actualDate, String status, String owner) {
        ArPlan p = new ArPlan();
        p.setArNo(arNo);
        p.setContractId(c.getId());
        p.setContractNo(c.getContractNo());
        p.setContractName(c.getProjectName());
        p.setCustomerId(c.getCustomerId());
        p.setCustomerName(c.getCustomerName());
        p.setAreaName(c.getAreaName());
        p.setHandlerDept(c.getHandlerDept());
        p.setStageNo(stageNo);
        p.setStageName(stageName);
        p.setDueAmount(dueAmt);
        p.setPaidAmount(paidAmt);
        p.setDueDate(dueDate);
        p.setActualPayDate(actualDate);
        p.setArStatus(status);
        p.setOwnerName(owner);
        arPlanRepository.save(p);
    }

    private void saveReceipt(String receiptNo, Contract c, LocalDate date, BigDecimal amt,
                             String method, String operator, String summary) {
        ArReceipt r = new ArReceipt();
        r.setReceiptNo(receiptNo);
        r.setContractId(c.getId());
        r.setContractNo(c.getContractNo());
        r.setContractName(c.getProjectName());
        r.setCustomerName(c.getCustomerName());
        r.setReceiveDate(date);
        r.setReceiveAmount(amt);
        r.setPaymentMethod(method);
        r.setOperatorName(operator);
        r.setAllocSummary(summary);
        r.setAllocDetailJson("[]");
        arReceiptRepository.save(r);
    }
}
