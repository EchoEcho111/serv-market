package com.cqpb.servmarket.member4.config;

import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.repository.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class Member4DataInitializer {

    private final ContractRepository contractRepository;
    private final AsServiceOrderRepository orderRepository;
    private final AsServiceTrackRepository trackRepository;
    private final AsReturnPumpRepository returnPumpRepository;
    private final AsEquipmentLedgerRepository equipmentRepository;
    private final AsMaintPlanRepository maintPlanRepository;
    private final AsExperienceRepository experienceRepository;
    private final IotSpaceNodeRepository spaceNodeRepository;
    private final IotMeterPointRepository meterPointRepository;
    private final IotAnalysisModelRepository analysisModelRepository;
    private final IotTelemetryRepository telemetryRepository;
    private final IotAlarmLogRepository alarmLogRepository;

    public Member4DataInitializer(ContractRepository contractRepository,
                                  AsServiceOrderRepository orderRepository,
                                  AsServiceTrackRepository trackRepository,
                                  AsReturnPumpRepository returnPumpRepository,
                                  AsEquipmentLedgerRepository equipmentRepository,
                                  AsMaintPlanRepository maintPlanRepository,
                                  AsExperienceRepository experienceRepository,
                                  IotSpaceNodeRepository spaceNodeRepository,
                                  IotMeterPointRepository meterPointRepository,
                                  IotAnalysisModelRepository analysisModelRepository,
                                  IotTelemetryRepository telemetryRepository,
                                  IotAlarmLogRepository alarmLogRepository) {
        this.contractRepository = contractRepository;
        this.orderRepository = orderRepository;
        this.trackRepository = trackRepository;
        this.returnPumpRepository = returnPumpRepository;
        this.equipmentRepository = equipmentRepository;
        this.maintPlanRepository = maintPlanRepository;
        this.experienceRepository = experienceRepository;
        this.spaceNodeRepository = spaceNodeRepository;
        this.meterPointRepository = meterPointRepository;
        this.analysisModelRepository = analysisModelRepository;
        this.telemetryRepository = telemetryRepository;
        this.alarmLogRepository = alarmLogRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedMember4Data() {
        if (equipmentRepository.count() > 0) {
            return;
        }
        seedEquipmentsAndPlans();
        seedOrdersReturnPumpsAndExperiences();
        seedIotModelsAndTelemetry();
    }

    private void seedEquipmentsAndPlans() {
        Contract c1 = contractRepository.findByContractNo("CQPB-2026-001").orElse(null);
        Contract c2 = contractRepository.findByContractNo("CQPB-2026-002").orElse(null);
        Contract c3 = contractRepository.findByContractNo("CQPB-2026-003").orElse(null);

        AsEquipmentLedger e1 = addEquip("EQ-CW-001", "川维1#高压锅炉给水泵", "DG155-67x9", "单体设备", c1,
                "中国石化重庆川维化工有限公司", LocalDate.now().minusMonths(10), LocalDate.now().minusMonths(9), LocalDate.now().plusMonths(15),
                "流量155m³/h | 扬程603m | 额定功率400kW | 转速2980rpm",
                "叶轮(2Cr13)×9、双端面机封(MF-140A)、滑动轴承(外供-SKF 7318B)、平衡盘(ZG2Cr13)");
        AsEquipmentLedger e2 = addEquip("EQ-CW-002", "川维2#高压锅炉给水泵(备机)", "DG155-67x9", "单体设备", c1,
                "中国石化重庆川维化工有限公司", LocalDate.now().minusMonths(10), LocalDate.now().minusMonths(9), LocalDate.now().minusDays(20),
                "流量155m³/h | 扬程603m | 额定功率400kW | 质保已到期",
                "叶轮(2Cr13)×9、双端面机封(MF-140A)、耐高温泵轴总成(ZD250-100)");
        AsEquipmentLedger e3 = addEquip("EQ-HD-001", "华东核电3号机组辅泵A列", "HD-300/140", "设备成套", c2,
                "国家电投华东核电工程有限公司", LocalDate.now().minusMonths(6), LocalDate.now().minusMonths(5), LocalDate.now().plusMonths(30),
                "核二级HAF601 | 流量300m³/h | 扬程140m | 防爆变频成套",
                "核级铸钢泵体、防爆变频柜(外供-ABB ACS880)、双端面核级机封");
        AsEquipmentLedger e4 = addEquip("EQ-NH-001", "南海平台三柱塞高压注水泵撬", "3ZB-160/32", "设备成套", c3,
                "中海油湛江海上油气开发中心", LocalDate.now().minusMonths(8), LocalDate.now().minusMonths(7), LocalDate.now().plusMonths(18),
                "排量160m³/h | 出口压力32MPa | 防爆撬装集成",
                "2205双相钢阀箱、陶瓷柱塞×3、安全泄压阀(外供-Crosby)");

        // 4.6.7.2 大类标准计划（每类严格1套） + 单台设备到期预警计划
        addPlan("CATEGORY", "高压锅炉给水泵", null, null, "高压锅炉给水泵通用维保标准", 90,
                "1.检查平衡盘轴向窜量(≤0.35mm)；2.复测前后轴承温升与振动烈度；3.更换润滑油并清洗回油滤网；4.校验机封冲洗液压力。",
                "停机泄压并挂牌上锁，核对联轴器冷态对中基准。", "MF-140A机封辅助O型圈、46#汽轮机润滑油、滤网芯", LocalDate.now().plusDays(40), "NORMAL");
        addPlan("CATEGORY", "核电辅助给水成套", null, null, "核电辅助给水成套通用维保标准", 180,
                "1.核级仪表精度标定；2.变频控制柜滤波电容与绝缘阻值测试；3.膜片联轴器力矩复紧。",
                "严格遵循核电站辐射防护与HAF601质保记录签署。", "核级膜片组、柜内冷却风机滤棉", LocalDate.now().plusDays(65), "NORMAL");

        addPlan("EQUIPMENT", "高压锅炉给水泵", e1.getId(), e1.getEquipmentNo(), e1.getEquipmentName(), 90,
                "年度中修：拆检轴承箱游隙、平衡盘间隙复测及机封动静环磨痕检查",
                "优先联动4.2.5呆滞库存准备ZD250-100转子备件", "MF-140A机械密封×1、SKF 7318B轴承×2", LocalDate.now().minusDays(5), "OVERDUE");
        addPlan("EQUIPMENT", "核电辅助给水成套", e3.getId(), e3.getEquipmentNo(), e3.getEquipmentName(), 120,
                "季度预防性巡检：测试在线振动传感器零点与变频器谐波",
                "提前7日向华东核电运维处提交入厂安全许可", "振动探头校准包、防爆密封垫", LocalDate.now().plusDays(8), "DUE_SOON");
        addPlan("EQUIPMENT", "海上注水往复泵", e4.getId(), e4.getEquipmentNo(), e4.getEquipmentName(), 90,
                "高压柱塞填料密封更换与曲轴箱润滑油光谱化验",
                "海上平台作业须配备防爆工具与H2S检测仪", "高压柱塞填料包×3、阀座密封件×6", LocalDate.now().plusDays(28), "NORMAL");
    }

    private AsEquipmentLedger addEquip(String no, String name, String model, String type, Contract con,
                                       String cust, LocalDate mDate, LocalDate fDate, LocalDate wDate,
                                       String runParams, String parts) {
        AsEquipmentLedger e = new AsEquipmentLedger();
        e.setEquipmentNo(no);
        e.setEquipmentName(name);
        e.setModel(model);
        e.setProductType(type);
        if (con != null) {
            e.setContractId(con.getId());
            e.setContractNo(con.getContractNo());
            e.setCustomerId(con.getCustomerId());
        }
        e.setCustomerName(cust);
        e.setManufactureDate(mDate);
        e.setFactoryDate(fDate);
        e.setWarrantyExpireDate(wDate);
        e.setRunParamsJson(runParams);
        e.setPartsConfigJson(parts);
        return equipmentRepository.save(e);
    }

    private void addPlan(String scope, String cat, Long eqId, String eqNo, String eqName, int cycle,
                         String items, String prec, String parts, LocalDate due, String alert) {
        AsMaintPlan p = new AsMaintPlan();
        p.setPlanScope(scope);
        p.setProductCategory(cat);
        p.setEquipmentId(eqId);
        p.setEquipmentNo(eqNo);
        p.setEquipmentName(eqName);
        p.setMaintCycleDays(cycle);
        p.setMaintItems(items);
        p.setPrecautions(prec);
        p.setPartsList(parts);
        p.setNextDueDate(due);
        p.setDueAlertStatus(alert);
        p.setActive(true);
        maintPlanRepository.save(p);
    }

    private void seedOrdersReturnPumpsAndExperiences() {
        Contract c1 = contractRepository.findByContractNo("CQPB-2026-001").orElse(null);
        Contract c2 = contractRepository.findByContractNo("CQPB-2026-002").orElse(null);
        Contract c3 = contractRepository.findByContractNo("CQPB-2026-003").orElse(null);

        // 工单1：无偿三包 待领导审批（演示4.6.1三包审批闸门）
        AsServiceOrder o1 = new AsServiceOrder();
        o1.setOrderNo("SH-2026-001");
        o1.setServiceType("WARRANTY");
        if (c1 != null) {
            o1.setContractId(c1.getId());
            o1.setContractNo(c1.getContractNo());
            o1.setContractName(c1.getProjectName());
            o1.setCustomerId(c1.getCustomerId());
        }
        o1.setCustomerName("中国石化重庆川维化工有限公司");
        o1.setRegion("西南片区");
        o1.setServiceTime(LocalDate.now().minusDays(1));
        o1.setRequestDesc("川维1#高压锅炉给水泵驱动端机械密封微量渗漏，设备在质保期内，客户申请无偿三包上门更换机封与复核对中。");
        o1.setPlanFileName("川维1#泵机封三包抢修方案.pdf");
        o1.setPartsFileName("MF-140A三包换件申请表.xlsx");
        o1.setAuditStatus("PENDING");
        o1.setStatus("AUDITING");
        o1.setCreatorName("刘晓梅");
        orderRepository.save(o1);

        // 工单2：故障处理 执行中（含外供件故障追溯记录）
        AsServiceOrder o2 = new AsServiceOrder();
        o2.setOrderNo("SH-2026-002");
        o2.setServiceType("FAULT");
        if (c2 != null) {
            o2.setContractId(c2.getId());
            o2.setContractNo(c2.getContractNo());
            o2.setContractName(c2.getProjectName());
            o2.setCustomerId(c2.getCustomerId());
        }
        o2.setCustomerName("国家电投华东核电工程有限公司");
        o2.setRegion("华东片区");
        o2.setServiceTime(LocalDate.now().minusDays(4));
        o2.setRequestDesc("3号机组辅泵A列变频控制柜偶发过流报警，泵组满载振动略有抬升，请求售后工程师现场排查。");
        o2.setAuditStatus("NOT_REQUIRED");
        o2.setStatus("PROCESSING");
        o2.setAssigneeUsername("dept_mgr");
        o2.setAssigneeName("王建军");
        o2.setEquipmentNo("EQ-HD-001");
        o2.setCreatorName("周志强");
        o2 = orderRepository.save(o2);

        AsServiceTrack t21 = new AsServiceTrack();
        t21.setOrderId(o2.getId());
        t21.setEquipmentNo("EQ-HD-001");
        t21.setHandlerName("王建军");
        t21.setTrackTime(LocalDateTime.now().minusDays(2));
        t21.setFaultReason("外供变频柜直流母线滤波电容容值衰减，引发低频转矩脉动及过流误报");
        t21.setSolution("已完成现场谐波录波并更换备用滤波模组，同步向ABB华东售后发起外供件质量追溯");
        t21.setReplacedParts("ABB ACS880 滤波电容模组×1");
        t21.setExternalPart(true);
        t21.setExternalVendor("ABB(中国)有限公司");
        t21.setExternalModel("ACS880-01-480A-3");
        trackRepository.save(t21);

        // 工单3：已完工待片区领导确认分配回访
        AsServiceOrder o3 = new AsServiceOrder();
        o3.setOrderNo("SH-2026-003");
        o3.setServiceType("PAID");
        if (c1 != null) {
            o3.setContractId(c1.getId());
            o3.setContractNo(c1.getContractNo());
            o3.setContractName(c1.getProjectName());
            o3.setCustomerId(c1.getCustomerId());
        }
        o3.setCustomerName("中国石化重庆川维化工有限公司");
        o3.setRegion("西南片区");
        o3.setServiceTime(LocalDate.now().minusDays(9));
        o3.setRequestDesc("川维2#泵(质保期外)平衡盘磨损导致轴向窜量偏大，客户委托有偿更换转子组件并采用呆滞库现货替代缩短工期。");
        o3.setAuditStatus("NOT_REQUIRED");
        o3.setStatus("DONE_WAIT_CONFIRM");
        o3.setAssigneeUsername("area_mgr");
        o3.setAssigneeName("李明远");
        o3.setEquipmentNo("EQ-CW-002");
        o3.setCompletedTime(LocalDateTime.now().minusDays(1));
        o3.setCreatorName("刘晓梅");
        o3 = orderRepository.save(o3);

        AsServiceTrack t31 = new AsServiceTrack();
        t31.setOrderId(o3.getId());
        t31.setEquipmentNo("EQ-CW-002");
        t31.setHandlerName("李明远");
        t31.setTrackTime(LocalDateTime.now().minusDays(2));
        t31.setFaultReason("长期低流量工况运行引起平衡盘局部干磨，间隙由0.20mm扩大至0.62mm");
        t31.setSolution("调用呆滞库ZD250-100耐高温泵轴转子总成完成现场更换，72小时连续满载试车振动1.6mm/s完全达标");
        t31.setReplacedParts("耐高温泵轴转子总成(ZD250-100)×1");
        t31.setExternalPart(false);
        trackRepository.save(t31);

        // 工单4：待销售员回访评价（EVALUATING）
        AsServiceOrder o4 = new AsServiceOrder();
        o4.setOrderNo("SH-2026-004");
        o4.setServiceType("INSTALL");
        if (c3 != null) {
            o4.setContractId(c3.getId());
            o4.setContractNo(c3.getContractNo());
            o4.setContractName(c3.getProjectName());
            o4.setCustomerId(c3.getCustomerId());
        }
        o4.setCustomerName("中海油湛江海上油气开发中心");
        o4.setRegion("华南片区");
        o4.setServiceTime(LocalDate.now().minusDays(15));
        o4.setRequestDesc("海上平台三柱塞高压注水泵撬出海前联合调试与安全阀起跳压力校验。");
        o4.setAuditStatus("NOT_REQUIRED");
        o4.setStatus("EVALUATING");
        o4.setAssigneeUsername("dept_mgr");
        o4.setAssigneeName("王建军");
        o4.setEquipmentNo("EQ-NH-001");
        o4.setCompletedTime(LocalDateTime.now().minusDays(3));
        o4.setEvaluatorUsername("sales_clerk");
        o4.setEvaluatorName("刘晓梅");
        o4.setCreatorName("王建军");
        orderRepository.save(o4);

        // 工单5：已闭单归档（CLOSED）
        AsServiceOrder o5 = new AsServiceOrder();
        o5.setOrderNo("SH-2026-005");
        o5.setServiceType("WARRANTY");
        if (c1 != null) {
            o5.setContractId(c1.getId());
            o5.setContractNo(c1.getContractNo());
            o5.setContractName(c1.getProjectName());
            o5.setCustomerId(c1.getCustomerId());
        }
        o5.setCustomerName("中国石化重庆川维化工有限公司");
        o5.setRegion("西南片区");
        o5.setServiceTime(LocalDate.now().minusDays(32));
        o5.setRequestDesc("川维1#给水泵非驱动端轴承温度瞬时升高至78℃，售后三包紧急拆检换油。");
        o5.setAuditStatus("APPROVED");
        o5.setAuditorName("张国华");
        o5.setAuditOpinion("核实三包期内，优先派工处理");
        o5.setAuditTime(LocalDateTime.now().minusDays(31));
        o5.setStatus("CLOSED");
        o5.setAssigneeUsername("area_mgr");
        o5.setAssigneeName("李明远");
        o5.setEquipmentNo("EQ-CW-001");
        o5.setCompletedTime(LocalDateTime.now().minusDays(28));
        o5.setEvaluatorUsername("sales_clerk");
        o5.setEvaluatorName("刘晓梅");
        o5.setEvalScore(5);
        o5.setEvalLevel("非常满意");
        o5.setEvalRemark("响应及时，12小时内恢复满负荷运行，客户高度评价重泵4S服务！");
        o5.setEvalTime(LocalDateTime.now().minusDays(26));
        o5.setCreatorName("刘晓梅");
        o5 = orderRepository.save(o5);

        AsServiceTrack t51 = new AsServiceTrack();
        t51.setOrderId(o5.getId());
        t51.setEquipmentNo("EQ-CW-001");
        t51.setHandlerName("李明远");
        t51.setTrackTime(LocalDateTime.now().minusDays(29));
        t51.setFaultReason("外供SKF角接触球轴承保持架微裂纹伴随润滑油进水乳化");
        t51.setSolution("更换新轴承与耐高温油封，冲洗油箱并加注46#合成汽轮机油，复测轴承温度稳定在56℃");
        t51.setReplacedParts("SKF 7318B角接触球轴承×2、油封×2");
        t51.setExternalPart(true);
        t51.setExternalVendor("斯凯孚(SKF)中国");
        t51.setExternalModel("7318 BECBM");
        trackRepository.save(t51);

        // 4.6.2/4.6.3 返厂泵与维修进度
        addReturnPump("CQPB-2026-001", "川维二期高压给水泵成套改造", "中国石化重庆川维化工有限公司", "高压锅炉给水泵(返厂大修)", "DG155-67x9",
                LocalDate.now().minusDays(14), "有偿", "一车间运行部计划：重配转子动平衡+9级叶轮激光熔覆修复", LocalDate.now().plusDays(2), LocalDate.now().plusDays(8), "扣套总装", 75,
                "川维返厂泵换件清单_v2.xlsx", "DG155拆解无损探伤报告.pdf");
        addReturnPump("CQPB-2026-003", "南海平台高压注水成套设备", "中海油湛江海上油气开发中心", "三柱塞高压往复泵阀箱", "3ZB-160/32",
                LocalDate.now().minusDays(6), "三包", "重型车间计划：双相钢阀座重新研磨与45MPa水压试验", LocalDate.now().plusDays(5), LocalDate.now().plusDays(11), "配件领料", 45,
                "南海泵阀箱三包领料单.xlsx", "阀箱内腔渗透检测报告.pdf");
        addReturnPump("CQPB-2026-002", "华东核电3号机组辅泵采购", "国家电投华东核电工程有限公司", "核级机械密封组件(返厂检验)", "MF-140A",
                LocalDate.now().minusDays(20), "三包", "质检中心计划：端面平面度干涉仪复检与气密试验合格待发", LocalDate.now().minusDays(3), LocalDate.now().plusDays(1), "待发货", 95,
                "核级机封返修清单.xlsx", "MF-140A干涉仪检测报告.pdf");

        // 4.6.7.3 售后维修经验知识库
        addExp("高压锅炉给水泵", LocalDate.now().minusDays(45), "振动超标",
                "DG系列多级泵在流量低于额定30%时出现低频剧烈抖动，伴随出口压力表大幅摆动与泵壳异响。",
                "1.核查最小流量再循环阀开度及背压孔板是否堵塞；2.复测入口除氧器液位与有效汽蚀余量NPSHa；3.调整自动再循环控制曲线，避免长时间小流量汽蚀运行。", "王建军");
        addExp("高压锅炉给水泵", LocalDate.now().minusDays(28), "机械故障",
                "驱动端轴承温度由55℃缓慢攀升至82℃以上，润滑油镜可见轻微乳化发白。",
                "1.立即取样化验油品含水率并检查轴承箱冷却水盘管是否微渗；2.拆检角接触球轴承游隙与保持架；3.更换耐高温骨架油封并复核联轴器热态对中。", "李明远");
        addExp("核电辅助给水成套", LocalDate.now().minusDays(18), "电气控制",
                "成套变频柜在机组切换工频/变频时偶发母线过流保护跳闸。",
                "1.导出变频器故障录波核查直流母线纹波电压；2.检测滤波电容ESR值与均压电阻；3.升级软启动斜坡时间参数并记录外供件批次反馈ABB。", "王建军");
        addExp("海上注水往复泵", LocalDate.now().minusDays(10), "密封泄漏",
                "3ZB高压柱塞泵填料函在30MPa高压注水工况下出现间歇性滴漏。",
                "1.检测陶瓷柱塞表面粗糙度与偏磨量；2.成套更换芳纶/聚四氟乙烯组合V型填料并按对角力矩分三次压紧压盖；3.保证填料滴水冷却流量稳定在1.5L/min。", "陈海峰");
    }

    private void addReturnPump(String cno, String cname, String cust, String pname, String pmodel,
                               LocalDate rtime, String rtype, String plan, LocalDate atime, LocalDate stime,
                               String stage, int pct, String partsFile, String teardownFile) {
        AsReturnPump rp = new AsReturnPump();
        rp.setContractNo(cno);
        rp.setContractName(cname);
        rp.setCustomerName(cust);
        rp.setPumpName(pname);
        rp.setPumpModel(pmodel);
        rp.setReturnTime(rtime);
        rp.setRepairType(rtype);
        rp.setPlanInfo(plan);
        rp.setAssemblyTime(atime);
        rp.setExpectedShipTime(stime);
        rp.setProgressStage(stage);
        rp.setProgressPercent(pct);
        rp.setPartsFileName(partsFile);
        rp.setTeardownFileName(teardownFile);
        returnPumpRepository.save(rp);
    }

    private void addExp(String devType, LocalDate date, String caseType, String symp, String sol, String author) {
        AsExperience e = new AsExperience();
        e.setDeviceType(devType);
        e.setCaseDate(date);
        e.setCaseType(caseType);
        e.setFaultSymptom(symp);
        e.setSolutionDetail(sol);
        e.setAuthorName(author);
        experienceRepository.save(e);
    }

    private void seedIotModelsAndTelemetry() {
        // 4.6.8.1 四级空间模型树（公司 → 厂区 → 水泵设备 → 表计）
        IotSpaceNode root = addNode(null, "COMPANY", "重庆水泵厂远程运维监控中心", "SP-CQPB", null, 1);
        IotSpaceNode area1 = addNode(root.getId(), "AREA", "川维化工动力车间(西南)", "SP-AREA-CW", null, 2);
        IotSpaceNode area2 = addNode(root.getId(), "AREA", "华东核电3号机组常规岛(华东)", "SP-AREA-HD", null, 3);
        IotSpaceNode dev1 = addNode(area1.getId(), "DEVICE", "EQ-CW-001 川维1#高压锅炉给水泵", "SP-DEV-CW01", "EQ-CW-001", 4);
        IotSpaceNode dev2 = addNode(area2.getId(), "DEVICE", "EQ-HD-001 华东核电辅泵A列", "SP-DEV-HD01", "EQ-HD-001", 5);

        // EQ-CW-001：5个实点表计 + 2个虚拟计算公式表计（实时水头扬程 + 轴功率估算）
        IotMeterPoint flow1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-F1", "出口流量计", "流量", "FLOW_CW01", "REAL", "m³/h", "1.0", "AUTO", "90", "185", null, "154.600", false);
        IotMeterPoint pin1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-PI1", "入口压力表", "压力", "PIN_CW01", "REAL", "MPa", "1.0", "AUTO", "0.4", "1.5", null, "0.820", false);
        IotMeterPoint pout1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-PO1", "出口压力表", "压力", "POUT_CW01", "REAL", "MPa", "1.0", "AUTO", "4.8", "7.2", null, "6.680", false);
        IotMeterPoint temp1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-T1", "驱动端轴承温度计", "温度", "TEMP_CW01", "REAL", "℃", "1.0", "AUTO", "20", "75", null, "61.400", false);
        IotMeterPoint vib1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-V1", "泵体振动烈度传感器", "振动", "VIB_CW01", "REAL", "mm/s", "1.0", "AUTO", "0", "4.5", null, "2.180", false);
        IotMeterPoint vHead1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-VH", "虚拟表计-实时计算扬程", "衍生指标", "V_HEAD_CW01", "VIRTUAL", "m", "1.0", "AUTO", "480", "680", "(POUT_CW01 - PIN_CW01) * 102", "597.720", false);
        IotMeterPoint vPower1 = addPoint(dev1.getId(), "EQ-CW-001", "MT-CW-VP", "虚拟表计-实时水力功率", "功率", "V_PWR_CW01", "VIRTUAL", "kW", "1.0", "AUTO", "180", "440", "FLOW_CW01 * (POUT_CW01 - PIN_CW01) * 0.34", "308.025", false);

        // EQ-HD-001：3个实点 + 1个虚拟表计（含1个高温预警演示点）
        IotMeterPoint flow2 = addPoint(dev2.getId(), "EQ-HD-001", "MT-HD-F1", "核电辅泵出口流量计", "流量", "FLOW_HD01", "REAL", "m³/h", "1.0", "AUTO", "200", "340", null, "294.500", false);
        IotMeterPoint temp2 = addPoint(dev2.getId(), "EQ-HD-001", "MT-HD-T1", "核电辅泵轴承温度", "温度", "TEMP_HD01", "REAL", "℃", "1.0", "AUTO", "20", "72", null, "74.800", true);
        IotMeterPoint vib2 = addPoint(dev2.getId(), "EQ-HD-001", "MT-HD-V1", "核电辅泵振动速度", "振动", "VIB_HD01", "REAL", "mm/s", "1.0", "AUTO", "0", "4.0", null, "2.450", false);
        IotMeterPoint vLoad2 = addPoint(dev2.getId(), "EQ-HD-001", "MT-HD-VL", "虚拟表计-负荷率指标", "衍生指标", "V_LOAD_HD01", "VIRTUAL", "%", "1.0", "AUTO", "40", "105", "FLOW_HD01 / 300 * 100", "98.167", false);

        // 分析模型树
        addAnalysisModel("川维1#高压给水泵核心水力对比模型", "BY_DEVICE", "高压锅炉给水泵", "FLOW_CW01,POUT_CW01,TEMP_CW01,V_HEAD_CW01", "对比流量、出口压力、轴承温度与实时虚拟扬程曲线");
        addAnalysisModel("全厂关键泵组轴承温升与振动健康模型", "BY_DEVICE", "跨设备健康监控", "TEMP_CW01,VIB_CW01,TEMP_HD01,VIB_HD01", "实时捕捉高温与超振早期故障征兆");
        addAnalysisModel("中石化川维化工客户专属运维模型", "BY_CUSTOMER", "川维化工", "FLOW_CW01,PIN_CW01,POUT_CW01,V_PWR_CW01", "按客户维度聚合能耗与水力输出报表");

        // 预置近12小时时序数据（支撑ECharts趋势曲线与日报/周报均值最值统计）
        LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        List<IotMeterPoint> seededPoints = List.of(flow1, pin1, pout1, temp1, vib1, vHead1, vPower1, flow2, temp2, vib2, vLoad2);
        for (int h = 11; h >= 0; h--) {
            LocalDateTime ts = now.minusHours(h);
            double wave = Math.sin(h * 0.65);
            for (IotMeterPoint mp : seededPoints) {
                double base = mp.getLatestValue().doubleValue();
                double delta = switch (mp.getMeterType()) {
                    case "流量" -> wave * 6.5;
                    case "压力" -> wave * 0.14;
                    case "温度" -> wave * 2.2 - (h == 0 && mp.getAlarmActive() ? 0 : 1.5);
                    case "振动" -> wave * 0.25;
                    case "衍生指标" -> wave * 8.5;
                    default -> wave * 12.0;
                };
                BigDecimal v = BigDecimal.valueOf(Math.max(0.1, base + delta)).setScale(3, RoundingMode.HALF_UP);
                IotTelemetry tel = new IotTelemetry();
                tel.setPointCode(mp.getPointCode());
                tel.setCollectTime(ts);
                tel.setRawValue(v);
                tel.setCalcValue(v);
                tel.setSourceType("AUTO");
                telemetryRepository.save(tel);
            }
        }

        // 预置报警记录（1条待确认超温报警 + 1条已确认历史报警）
        IotAlarmLog a1 = new IotAlarmLog();
        a1.setPointCode("TEMP_HD01");
        a1.setMeterName("核电辅泵轴承温度");
        a1.setEquipmentNo("EQ-HD-001");
        a1.setAlarmValue(new BigDecimal("74.800"));
        a1.setThresholdDesc("超出上限 72℃");
        a1.setSeverity("CRITICAL");
        a1.setAlarmTime(LocalDateTime.now().minusMinutes(12));
        a1.setAckStatus("UNACKED");
        alarmLogRepository.save(a1);

        IotAlarmLog a2 = new IotAlarmLog();
        a2.setPointCode("VIB_CW01");
        a2.setMeterName("泵体振动烈度传感器");
        a2.setEquipmentNo("EQ-CW-001");
        a2.setAlarmValue(new BigDecimal("4.920"));
        a2.setThresholdDesc("超出上限 4.5mm/s");
        a2.setSeverity("WARN");
        a2.setAlarmTime(LocalDateTime.now().minusHours(5));
        a2.setAckStatus("ACKED");
        a2.setAckBy("王建军");
        a2.setAckTime(LocalDateTime.now().minusHours(4));
        alarmLogRepository.save(a2);
    }

    private IotSpaceNode addNode(Long parentId, String type, String name, String code, String eqNo, int sort) {
        IotSpaceNode n = new IotSpaceNode();
        n.setParentId(parentId);
        n.setNodeType(type);
        n.setNodeName(name);
        n.setNodeCode(code);
        n.setEquipmentNo(eqNo);
        n.setSortOrder(sort);
        return spaceNodeRepository.save(n);
    }

    private IotMeterPoint addPoint(Long nodeId, String eqNo, String mCode, String mName, String mType,
                                   String pCode, String pType, String unit, String ratio, String mode,
                                   String min, String max, String formula, String latest, boolean alarm) {
        IotMeterPoint p = new IotMeterPoint();
        p.setSpaceNodeId(nodeId);
        p.setEquipmentNo(eqNo);
        p.setMeterCode(mCode);
        p.setMeterName(mName);
        p.setMeterType(mType);
        p.setPointCode(pCode);
        p.setPointType(pType);
        p.setUnit(unit);
        p.setRatio(new BigDecimal(ratio));
        p.setCollectMode(mode);
        if (min != null) p.setAlarmMin(new BigDecimal(min));
        if (max != null) p.setAlarmMax(new BigDecimal(max));
        p.setFormulaExpr(formula);
        p.setLatestValue(new BigDecimal(latest));
        p.setLatestTime(LocalDateTime.now());
        p.setAlarmActive(alarm);
        return meterPointRepository.save(p);
    }

    private void addAnalysisModel(String name, String type, String group, String codes, String desc) {
        IotAnalysisModel m = new IotAnalysisModel();
        m.setModelName(name);
        m.setClassifyType(type);
        m.setGroupName(group);
        m.setBoundPointCodes(codes);
        m.setDescription(desc);
        analysisModelRepository.save(m);
    }
}
