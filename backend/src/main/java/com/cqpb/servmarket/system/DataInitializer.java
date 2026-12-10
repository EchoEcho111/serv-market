package com.cqpb.servmarket.system;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.entity.ContractApprovalNode;
import com.cqpb.servmarket.member3.entity.ContractExecProgress;
import com.cqpb.servmarket.member3.entity.ContractItem;
import com.cqpb.servmarket.member3.entity.ContractPerfRatio;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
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
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SysUserRepository userRepository,
                           BaseCustomerRepository customerRepository,
                           SalesOpportunityStubRepository oppRepository,
                           ContractRepository contractRepository,
                           ArPlanRepository arPlanRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.oppRepository = oppRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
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
        BaseCustomer c3 = createCustomer("KH-2026-003", "华北钢铁集团京唐能源动力厂", "华北片区", "冶金钢铁", "终端客户", "赵德明", "河北省唐山市曹妃甸工业区", "0315-8821045", "AA", new BigDecimal("480000.00"));
        BaseCustomer c4 = createCustomer("KH-2026-004", "中海油湛江海上油气开发中心", "华南片区", "海洋油气", "外贸合作", "陈海峰", "广东省湛江市坡头区南油大道", "0759-3902218", "AAA", new BigDecimal("960000.00"));

        createOpp("OPP-2026-011", "川维化工高压锅炉给水泵技改", "川维二期高压给水泵成套改造", c1.getId(), c1.getCustomerName(), "西南片区", new BigDecimal("1800000.00"), "WON");
        createOpp("OPP-2026-012", "华东核电辅助给水多级离心泵标段", "华东核电3号机组辅泵采购", c2.getId(), c2.getCustomerName(), "华东片区", new BigDecimal("3300000.00"), "WON");
        createOpp("OPP-2026-013", "京唐钢厂高压除鳞泵组增容", "京唐热轧线除鳞系统扩容", c3.getId(), c3.getCustomerName(), "华北片区", new BigDecimal("960000.00"), "TRACKING");
        createOpp("OPP-2026-014", "南海油田注水往复泵成套出口", "南海平台高压注水成套设备", c4.getId(), c4.getCustomerName(), "华南片区", new BigDecimal("2400000.00"), "WON");

        seedContractsAndAr(c1, c2, c3, c4);
    }

    private void initUsers() {
        createUser("admin", "系统管理员", "ADMIN", "信息中心", "全厂");
        createUser("area_mgr", "李明远", "AREA_MGR", "销售处", "西南片区");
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

    private void createOpp(String no, String name, String project, Long custId, String custName,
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
        oppRepository.save(o);
    }

    private void seedContractsAndAr(BaseCustomer c1, BaseCustomer c2, BaseCustomer c3, BaseCustomer c4) {
        // 合同1：已审结执行中，含1笔逾期应收款便于直观演示标红预警
        Contract con1 = buildContract("CQPB-2026-001", "川维二期高压给水泵成套改造", "OPP-2026-011",
                c1, "西南片区", "销售处", "刘晓梅", new BigDecimal("1800000.00"), new BigDecimal("1080000.00"),
                LocalDate.now().minusMonths(4), LocalDate.now().plusDays(25), "APPROVED", 5);
        addItem(con1, "标准产品", "DG155-67x9", "单体设备", "多级离心泵", "高压锅炉给水泵", 2, new BigDecimal("680000.00"), false);
        addItem(con1, "降库产品", "ZD250-100", "备品备件", "呆滞替代转子", "耐高温泵轴组件(降库)", 2, new BigDecimal("220000.00"), true);
        addRatio(con1, "李明远", "西南片区", new BigDecimal("70.00"));
        addRatio(con1, "刘晓梅", "西南片区", new BigDecimal("30.00"));
        addFourNodes(con1, true, 5);
        setProgress(con1, "已完成", "已完成", "已完成", "加工中", "待装配", 78);
        con1 = contractRepository.save(con1);

        saveArPlan("AR-2026-001-1", con1, 1, "预付款(30%)", new BigDecimal("540000.00"), new BigDecimal("540000.00"), LocalDate.now().minusMonths(3), LocalDate.now().minusMonths(3), "PAID", "刘晓梅");
        saveArPlan("AR-2026-001-2", con1, 2, "进度款(30%)", new BigDecimal("540000.00"), new BigDecimal("540000.00"), LocalDate.now().minusMonths(1), LocalDate.now().minusDays(25), "PAID", "刘晓梅");
        saveArPlan("AR-2026-001-3", con1, 3, "发货款(30%)", new BigDecimal("540000.00"), BigDecimal.ZERO, LocalDate.now().minusDays(12), null, "OVERDUE", "刘晓梅");
        saveArPlan("AR-2026-001-4", con1, 4, "质保金(10%)", new BigDecimal("180000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(6), null, "UNPAID", "刘晓梅");

        // 合同2：四级审批进行中（停在第3级公司领导）
        Contract con2 = buildContract("CQPB-2026-002", "华东核电3号机组辅泵采购", "OPP-2026-012",
                c2, "华东片区", "成套处", "王建军", new BigDecimal("3300000.00"), new BigDecimal("1650000.00"),
                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(3), "PENDING", 3);
        addItem(con2, "标准产品", "HD-300/140", "设备成套", "核电辅助给水成套", "核二级电动辅助给水泵组", 3, new BigDecimal("1100000.00"), false);
        addRatio(con2, "王建军", "华东片区", new BigDecimal("100.00"));
        addFourNodes(con2, false, 3);
        setProgress(con2, "已完成", "进行中", "采购中", "未开始", "未开始", 35);
        con2 = contractRepository.save(con2);

        saveArPlan("AR-2026-002-1", con2, 1, "首付款(50%)", new BigDecimal("1650000.00"), new BigDecimal("1650000.00"), LocalDate.now().minusDays(40), LocalDate.now().minusDays(38), "PAID", "王建军");
        saveArPlan("AR-2026-002-2", con2, 2, "到货验收款(40%)", new BigDecimal("1320000.00"), BigDecimal.ZERO, LocalDate.now().plusDays(18), null, "UNPAID", "王建军");
        saveArPlan("AR-2026-002-3", con2, 3, "质保金(10%)", new BigDecimal("330000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(12), null, "UNPAID", "王建军");

        // 合同3：外贸处已审结，全额履约中
        Contract con3 = buildContract("CQPB-2026-003", "南海平台高压注水成套设备", "OPP-2026-014",
                c4, "华南片区", "外贸处", "陈海峰", new BigDecimal("2400000.00"), new BigDecimal("1440000.00"),
                LocalDate.now().minusMonths(3), LocalDate.now().plusDays(40), "APPROVED", 5);
        addItem(con3, "标准产品", "3ZB-160/32", "设备成套", "高压注水往复泵", "海上平台三柱塞注水泵撬", 2, new BigDecimal("1200000.00"), false);
        addRatio(con3, "李明远", "华南片区", new BigDecimal("60.00"));
        addRatio(con3, "王建军", "西南片区", new BigDecimal("40.00"));
        addFourNodes(con3, true, 5);
        setProgress(con3, "已完成", "已完成", "已完成", "已完成", "装配中", 90);
        con3 = contractRepository.save(con3);

        saveArPlan("AR-2026-003-1", con3, 1, "签约预付款(40%)", new BigDecimal("960000.00"), new BigDecimal("960000.00"), LocalDate.now().minusMonths(2), LocalDate.now().minusMonths(2), "PAID", "刘晓梅");
        saveArPlan("AR-2026-003-2", con3, 2, "出厂试车款(40%)", new BigDecimal("960000.00"), new BigDecimal("480000.00"), LocalDate.now().minusDays(5), null, "OVERDUE", "刘晓梅");
        saveArPlan("AR-2026-003-3", con3, 3, "终验质保款(20%)", new BigDecimal("480000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(5), null, "UNPAID", "刘晓梅");

        // 合同4：草稿待配置审批节点
        Contract con4 = buildContract("CQPB-2026-004", "京唐热轧线除鳞系统扩容", "OPP-2026-013",
                c3, "华北片区", "销售处", "刘晓梅", new BigDecimal("960000.00"), BigDecimal.ZERO,
                LocalDate.now(), LocalDate.now().plusMonths(4), "DRAFT", 0);
        addItem(con4, "标准产品", "D280-95x6", "单体设备", "高压除鳞泵", "冶金高压除鳞离心泵", 1, new BigDecimal("960000.00"), false);
        addRatio(con4, "刘晓梅", "华北片区", new BigDecimal("100.00"));
        setProgress(con4, "未开始", "未开始", "未开始", "未开始", "未开始", 0);
        con4 = contractRepository.save(con4);

        saveArPlan("AR-2026-004-1", con4, 1, "预付款(30%)", new BigDecimal("288000.00"), BigDecimal.ZERO, LocalDate.now().plusDays(15), null, "UNPAID", "刘晓梅");
        saveArPlan("AR-2026-004-2", con4, 2, "发货验收款(70%)", new BigDecimal("672000.00"), BigDecimal.ZERO, LocalDate.now().plusMonths(4), null, "UNPAID", "刘晓梅");
    }

    private Contract buildContract(String no, String project, String oppNo, BaseCustomer cust, String area,
                                   String dept, String handler, BigDecimal total, BigDecimal paid,
                                   LocalDate signDate, LocalDate deliveryDate, String status, int level) {
        Contract c = new Contract();
        c.setContractNo(no);
        c.setProjectName(project);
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
        return c;
    }

    private void addItem(Contract c, String itemType, String model, String cat, String subCat,
                         String name, int qty, BigDecimal price, boolean stagnant) {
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

    private void addFourNodes(Contract c, boolean allApproved, int currentLevel) {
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
            n.setLevelOrder(lv);
            n.setLevelName(def[1]);
            n.setApproverUsername(def[2]);
            n.setApproverName(def[3]);
            if (allApproved || lv < currentLevel) {
                n.setStatus("APPROVED");
                n.setOpinion("条款及价格合规，同意通过");
                n.setApproveTime(LocalDateTime.now().minusDays(10L - lv));
            } else {
                n.setStatus("WAITING");
            }
            c.getApprovalNodes().add(n);
        }
    }

    private void setProgress(Contract c, String d, String p, String pu, String m, String a, int pct) {
        ContractExecProgress ep = new ContractExecProgress();
        ep.setContract(c);
        ep.setDesignStatus(d);
        ep.setProductionStatus(p);
        ep.setPurchaseStatus(pu);
        ep.setManufactureStatus(m);
        ep.setAssemblyStatus(a);
        ep.setOverallPercent(pct);
        c.setExecProgress(ep);
    }

    private void saveArPlan(String arNo, Contract c, int stageNo, String stageName, BigDecimal dueAmt,
                            BigDecimal paidAmt, LocalDate dueDate, LocalDate actualDate, String status, String owner) {
        ArPlan p = new ArPlan();
        p.setArNo(arNo);
        p.setContractId(c.getId());
        p.setContractNo(c.getContractNo());
        p.setContractName(c.getProjectName());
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
}
