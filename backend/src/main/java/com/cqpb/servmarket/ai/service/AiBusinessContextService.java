package com.cqpb.servmarket.ai.service;

import com.cqpb.servmarket.ai.dto.AiDtos;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.entity.BaseProduct;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member1.repository.BaseProductRepository;
import com.cqpb.servmarket.member2.entity.SalesBid;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesBidRepository;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.cqpb.servmarket.member3.service.BiAnalyticsService;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class AiBusinessContextService {

    public record GroundedContext(
            String intent,
            String contextText,
            List<AiDtos.CitationItem> citations,
            List<String> followUps
    ) {}

    private final BaseCustomerRepository customerRepository;
    private final BaseProductRepository productRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final SalesBidRepository bidRepository;
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final BiAnalyticsService biAnalyticsService;
    private final AsServiceOrderRepository serviceOrderRepository;
    private final AsEquipmentLedgerRepository equipmentLedgerRepository;
    private final AsExperienceRepository experienceRepository;
    private final IotMeterPointRepository meterPointRepository;
    private final IotAlarmLogRepository alarmLogRepository;

    public AiBusinessContextService(BaseCustomerRepository customerRepository,
                                    BaseProductRepository productRepository,
                                    SalesOpportunityStubRepository oppRepository,
                                    StagnantItemStubRepository stagnantRepository,
                                    SalesBidRepository bidRepository,
                                    ContractRepository contractRepository,
                                    ArPlanRepository arPlanRepository,
                                    BiAnalyticsService biAnalyticsService,
                                    AsServiceOrderRepository serviceOrderRepository,
                                    AsEquipmentLedgerRepository equipmentLedgerRepository,
                                    AsExperienceRepository experienceRepository,
                                    IotMeterPointRepository meterPointRepository,
                                    IotAlarmLogRepository alarmLogRepository) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.oppRepository = oppRepository;
        this.stagnantRepository = stagnantRepository;
        this.bidRepository = bidRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
        this.biAnalyticsService = biAnalyticsService;
        this.serviceOrderRepository = serviceOrderRepository;
        this.equipmentLedgerRepository = equipmentLedgerRepository;
        this.experienceRepository = experienceRepository;
        this.meterPointRepository = meterPointRepository;
        this.alarmLogRepository = alarmLogRepository;
    }

    public String detectIntent(String message, String explicitDomain) {
        if (explicitDomain != null && !"ALL".equalsIgnoreCase(explicitDomain) && !explicitDomain.isBlank()) {
            return explicitDomain.toUpperCase();
        }
        String q = message == null ? "" : message.toLowerCase();
        if (containsAny(q, "逾期", "应收", "回款", "催收", "账龄", "欠款", "到款")) return "AR";
        if (containsAny(q, "合同", "审批", "履约", "产线", "交期", "签约", "毛利", "经营", "看板", "决策")) return "CONTRACT_BI";
        if (containsAny(q, "iot", "报警", "告警", "振动", "温度", "压力", "诊断", "售后", "工单", "4s", "维修", "故障", "水泵故障", "汽蚀")) return "IOT_SERVICE";
        if (containsAny(q, "呆滞", "降库", "选型", "报价", "商机", "机会", "投标", "客户", "产品", "流量", "扬程")) return "SALES_STOCK";
        return "OVERVIEW";
    }

    @Transactional(readOnly = true)
    public GroundedContext buildContext(String message, String domain) {
        String intent = detectIntent(message, domain);
        StringBuilder sb = new StringBuilder();
        List<AiDtos.CitationItem> citations = new ArrayList<>();
        List<String> followUps = new ArrayList<>();

        // Always attach compact global enterprise KPIs
        Map<String, Object> bi = biAnalyticsService.buildFullAnalytics("ALL", "ALL");
        @SuppressWarnings("unchecked")
        Map<String, Object> kpis = (Map<String, Object>) bi.get("kpis");
        List<ArPlan> allPlans = arPlanRepository.findAll();
        List<ArPlan> overduePlans = allPlans.stream().filter(p -> "OVERDUE".equals(p.getArStatus())).toList();
        List<Contract> allContracts = contractRepository.findAll();
        List<IotAlarmLog> unackedAlarms = alarmLogRepository.findAllByOrderByAlarmTimeDescIdDesc().stream()
                .filter(a -> "UNACKED".equals(a.getAckStatus())).toList();
        List<StagnantItemStub> availStagnant = stagnantRepository.findAll().stream()
                .filter(s -> "AVAILABLE".equals(s.getStatus())).toList();
        List<AsServiceOrder> openOrders = serviceOrderRepository.findAll().stream()
                .filter(o -> !"CLOSED".equals(o.getStatus())).toList();

        sb.append("【全厂实时经营基线】\n");
        sb.append(String.format("- 销售合同：%d 份，签约总额 %s 万元，已回款 %s 万元（综合回款率 %s%%），待收 %s 万元\n",
                allContracts.size(),
                toWan((BigDecimal) kpis.get("totalContractAmount")),
                toWan((BigDecimal) kpis.get("totalPaidAmount")),
                kpis.get("collectionRate"),
                toWan((BigDecimal) kpis.get("totalUnpaidAmount"))));
        sb.append(String.format("- 逾期应收：%d 笔，逾期总额 %s 万元；全厂平均生产履约进度 %s%%；呆滞转化合同额 %s 万元\n",
                overduePlans.size(),
                toWan((BigDecimal) kpis.get("overdueAmount")),
                kpis.get("avgExecPercent"),
                toWan((BigDecimal) kpis.get("stagnantContribution"))));
        sb.append(String.format("- 客户档案：%d 家，产品档案：%d 款，在途商机：%d 个，可用呆滞件：%d 项\n",
                customerRepository.count(), productRepository.count(), oppRepository.count(), availStagnant.size()));
        sb.append(String.format("- 售后服务：未闭环工单 %d 单，4S在册机组 %d 台，IoT 未确认越限报警 %d 条\n\n",
                openOrders.size(), equipmentLedgerRepository.count(), unackedAlarms.size()));

        if ("AR".equals(intent) || "OVERVIEW".equals(intent) || "CONTRACT_BI".equals(intent)) {
            sb.append("【逾期及重点应收账款明细】\n");
            overduePlans.stream()
                    .sorted(Comparator.comparing(ArPlan::getUnpaidAmount).reversed())
                    .forEach(p -> sb.append(String.format("  * %s | 客户:%s | 合同:%s(%s) | 阶段:%s | 待收:%s万 | 逾期:%d天 | 责任人:%s\n",
                            p.getArNo(), p.getCustomerName(), p.getContractNo(), p.getContractName(),
                            p.getStageName(), toWan(p.getUnpaidAmount()), p.getOverdueDays(), p.getOwnerName())));
            if (overduePlans.isEmpty()) {
                sb.append("  * 当前无逾期应收计划。\n");
            }
            citations.add(new AiDtos.CitationItem(
                    "应收账款",
                    overduePlans.size() + " 笔逾期计划",
                    "逾期合计 " + toWan((BigDecimal) kpis.get("overdueAmount")) + " 万元",
                    "/member3/receivables"
            ));
        }

        if ("CONTRACT_BI".equals(intent) || "OVERVIEW".equals(intent)) {
            sb.append("\n【合同审批与履约进度明细】\n");
            for (Contract c : allContracts) {
                int execPct = c.getExecProgress() != null ? c.getExecProgress().getOverallPercent() : 0;
                sb.append(String.format("  * %s | %s | 客户:%s | 片区:%s | 金额:%s万 | 已收:%s万 | 审批:%s(L%d) | 履约:%d%%\n",
                        c.getContractNo(), c.getProjectName(), c.getCustomerName(), c.getAreaName(),
                        toWan(c.getTotalAmount()), toWan(c.getPaidAmount()),
                        c.getApprovalStatus(), c.getCurrentLevel(), execPct));
            }
            citations.add(new AiDtos.CitationItem(
                    "合同与BI",
                    allContracts.size() + " 份销售合同",
                    "签约 " + toWan((BigDecimal) kpis.get("totalContractAmount")) + " 万元 · 回款率 " + kpis.get("collectionRate") + "%",
                    "/member3/bi"
            ));
        }

        if ("SALES_STOCK".equals(intent) || "OVERVIEW".equals(intent)) {
            List<BaseCustomer> customers = customerRepository.findAll();
            List<BaseProduct> products = productRepository.findAll();
            List<SalesOpportunityStub> opps = oppRepository.findAll();
            List<SalesBid> bids = bidRepository.findAll();

            sb.append("\n【在途商机与投标项目】\n");
            for (SalesOpportunityStub o : opps) {
                sb.append(String.format("  * %s | %s | 客户:%s | 行业:%s | 片区:%s | 预算:%s万 | 阶段:%s | 状态:%s\n",
                        o.getOppNo(), o.getOppName(), o.getCustomerName(), o.getIndustry(),
                        o.getAreaName(), toWan(o.getBudgetAmount()), o.getStage(), o.getStatus()));
            }
            if (!bids.isEmpty()) {
                sb.append("  * 投标项目数：").append(bids.size()).append("\n");
            }
            sb.append("\n【核心水泵产品档案】\n");
            for (BaseProduct p : products) {
                sb.append(String.format("  * %s (%s) | 类型:%s | 型号:%s | 参数:%s | 参考价:%s万 | 交期:%s\n",
                        p.getProductName(), p.getProductCode(), p.getProductType(), p.getModel(),
                        safe(p.getSpecParams()), toWan(p.getRefPrice()), safe(p.getDeliveryCycle())));
            }
            sb.append("\n【当前可用呆滞库存清单（优先降库消纳）】\n");
            for (StagnantItemStub s : availStagnant) {
                sb.append(String.format("  * 图号:%s | %s (%s) | 分类:%s | 数量:%d | 账龄:%d天 | 流量:%s m³/h | 扬程:%s m | 功率:%s kW | 原价:%s万 -> 降库价:%s万\n",
                        s.getDrawingNo(), s.getName(), s.getModel(), s.getProductCategory(), s.getQty(),
                        s.getStockAgeDays(), s.getFlowRate(), s.getHeadLift(), s.getMotorPower(),
                        toWan(s.getOriginalPrice()), toWan(s.getStagnantPrice())));
            }
            if (!customers.isEmpty()) {
                sb.append("\n【重点客户信用概览】\n");
                customers.stream().limit(6).forEach(cu -> sb.append(String.format("  * %s | 行业:%s | 片区:%s | 信用:%s | 欠款:%s万\n",
                        cu.getCustomerName(), safe(cu.getIndustry()), safe(cu.getAreaName()),
                        safe(cu.getCreditLevel()), toWan(cu.getDebtAmount()))));
            }
            citations.add(new AiDtos.CitationItem(
                    "售前与降库",
                    opps.size() + " 个商机 · " + availStagnant.size() + " 项可用呆滞件",
                    "产品档案 " + products.size() + " 款",
                    "/member2/inventory"
            ));
        }

        if ("IOT_SERVICE".equals(intent) || "OVERVIEW".equals(intent)) {
            List<IotMeterPoint> points = meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();
            List<AsEquipmentLedger> equips = equipmentLedgerRepository.findAll();
            List<AsExperience> exps = experienceRepository.findAll();

            sb.append("\n【IoT 实时监测点位与告警】\n");
            for (IotMeterPoint pt : points) {
                String flag = Boolean.TRUE.equals(pt.getAlarmActive()) ? "[超限告警!]" : "[正常]";
                sb.append(String.format("  * %s %s(%s) | %s | 当前值:%s%s | 阈值:[%s~%s] %s\n",
                        flag, pt.getEquipmentNo(), pt.getPointCode(), pt.getMeterName(),
                        pt.getLatestValue(), safe(pt.getUnit()), pt.getAlarmMin(), pt.getAlarmMax(),
                        "VIRTUAL".equals(pt.getPointType()) ? "公式:" + pt.getFormulaExpr() : ""));
            }
            sb.append("\n【售后工单与4S机组】\n");
            for (AsServiceOrder o : openOrders) {
                sb.append(String.format("  * %s | 类型:%s | 客户:%s | 设备:%s | 状态:%s | 诉求:%s\n",
                        o.getOrderNo(), o.getServiceType(), o.getCustomerName(), safe(o.getEquipmentNo()),
                        o.getStatus(), safe(o.getRequestDesc())));
            }
            for (AsEquipmentLedger eq : equips) {
                sb.append(String.format("  * 4S台账:%s | %s (%s) | 客户:%s | 质保至:%s\n",
                        eq.getEquipmentNo(), eq.getEquipmentName(), eq.getModel(), eq.getCustomerName(), eq.getWarrantyExpireDate()));
            }
            sb.append("\n【历史维修经验库】\n");
            exps.stream().limit(4).forEach(e -> sb.append(String.format("  * [%s/%s] 现象:%s -> 处理:%s\n",
                    e.getDeviceType(), e.getCaseType(), e.getFaultSymptom(), e.getSolutionDetail())));

            citations.add(new AiDtos.CitationItem(
                    "运维与售后",
                    unackedAlarms.size() + " 条未确认告警 · " + openOrders.size() + " 单在途工单",
                    "监测点位 " + points.size() + " 个 · 4S机组 " + equips.size() + " 台",
                    "/member4/iot-monitor"
            ));
        }

        // Context-aware follow-up suggestions
        switch (intent) {
            case "AR" -> followUps.addAll(List.of(
                    "按逾期金额和客户信用排序，给出本周催收优先清单",
                    "帮我起草一份针对最大逾期笔数的正式催款函",
                    "对比各片区回款率，找出回款最慢的片区原因"
            ));
            case "CONTRACT_BI" -> followUps.addAll(List.of(
                    "生成本季度管理层经营复盘简报和三大红灯预警",
                    "哪些合同还停留在审批中？请列出当前卡点节点",
                    "分析生产执行五工序中的主要瓶颈环节"
            ));
            case "IOT_SERVICE" -> followUps.addAll(List.of(
                    "结合温度与振动点位，深度诊断当前超限设备的故障根因",
                    "汇总当前未闭环售后工单，建议优先派工顺序",
                    "根据历史维修经验库，给出汽蚀与轴承温升预防清单"
            ));
            case "SALES_STOCK" -> followUps.addAll(List.of(
                    "哪些呆滞库存可以匹配当前在途商机并实现降库？",
                    "客户需要流量320m³/h、扬程180m的高压锅炉给水泵，如何选型报价？",
                    "评估高信用重点客户的复购潜力与跟进策略"
            ));
            default -> followUps.addAll(List.of(
                    "汇总当前逾期应收风险并给出催收优先级",
                    "排查当前 IoT 超限报警设备并给出检修步骤",
                    "有哪些呆滞库存可以优先推荐给在途商机？"
            ));
        }

        return new GroundedContext(intent, sb.toString(), citations, followUps);
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    public static String toWan(BigDecimal amount) {
        if (amount == null) return "0.00";
        return amount.divide(BigDecimal.valueOf(10000), 2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safe(String v) {
        return v == null || v.isBlank() ? "-" : v;
    }
}
