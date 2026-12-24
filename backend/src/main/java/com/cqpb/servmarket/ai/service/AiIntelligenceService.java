package com.cqpb.servmarket.ai.service;

import com.cqpb.servmarket.ai.dto.AiDtos;
import com.cqpb.servmarket.ai.entity.AiChatMessage;
import com.cqpb.servmarket.ai.entity.AiChatSession;
import com.cqpb.servmarket.ai.repository.AiChatMessageRepository;
import com.cqpb.servmarket.ai.repository.AiChatSessionRepository;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.entity.BaseProduct;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member1.repository.BaseProductRepository;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.cqpb.servmarket.member3.service.BiAnalyticsService;
import com.cqpb.servmarket.member4.entity.AsEquipmentLedger;
import com.cqpb.servmarket.member4.entity.AsExperience;
import com.cqpb.servmarket.member4.entity.IotAlarmLog;
import com.cqpb.servmarket.member4.entity.IotMeterPoint;
import com.cqpb.servmarket.member4.repository.AsEquipmentLedgerRepository;
import com.cqpb.servmarket.member4.repository.AsExperienceRepository;
import com.cqpb.servmarket.member4.repository.IotAlarmLogRepository;
import com.cqpb.servmarket.member4.repository.IotMeterPointRepository;
import com.cqpb.servmarket.member4.service.IotMonitorService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
public class AiIntelligenceService {

    private static final String SYSTEM_COPILOT_PROMPT = """
            你是「重庆水泵厂有限责任公司·营销及服务一体化管理系统」的专属 AI 智脑助手（水泵智脑）。
            职责：基于系统实时查询到的真实业务数据，为营销人员、合同财务人员、售后工程师和管理层提供精准、可落地的分析与决策建议。
            严格规范：
            1. 所有金额、合同号、客户名、设备编号、传感器数值必须严格依据【业务数据上下文】，禁止编造不存在的数字或单据。
            2. 使用清晰的结构化 Markdown（标题、加粗要点、项目列表、表格），简洁专业、结论先行。
            3. 金额统一标注「万元」，风险与建议要具体到可执行的下一步动作。
            """;

    private final LlmClientService llmClient;
    private final AiBusinessContextService contextService;
    private final AiChatSessionRepository sessionRepository;
    private final AiChatMessageRepository messageRepository;
    private final BaseProductRepository productRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final BaseCustomerRepository customerRepository;
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final BiAnalyticsService biAnalyticsService;
    private final IotMonitorService iotMonitorService;
    private final IotMeterPointRepository meterPointRepository;
    private final IotAlarmLogRepository alarmLogRepository;
    private final AsEquipmentLedgerRepository equipmentLedgerRepository;
    private final AsExperienceRepository experienceRepository;
    private final ObjectMapper objectMapper;

    public AiIntelligenceService(LlmClientService llmClient,
                                 AiBusinessContextService contextService,
                                 AiChatSessionRepository sessionRepository,
                                 AiChatMessageRepository messageRepository,
                                 BaseProductRepository productRepository,
                                 SalesOpportunityStubRepository oppRepository,
                                 StagnantItemStubRepository stagnantRepository,
                                 BaseCustomerRepository customerRepository,
                                 ContractRepository contractRepository,
                                 ArPlanRepository arPlanRepository,
                                 BiAnalyticsService biAnalyticsService,
                                 IotMonitorService iotMonitorService,
                                 IotMeterPointRepository meterPointRepository,
                                 IotAlarmLogRepository alarmLogRepository,
                                 AsEquipmentLedgerRepository equipmentLedgerRepository,
                                 AsExperienceRepository experienceRepository,
                                 ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.contextService = contextService;
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.productRepository = productRepository;
        this.oppRepository = oppRepository;
        this.stagnantRepository = stagnantRepository;
        this.customerRepository = customerRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
        this.biAnalyticsService = biAnalyticsService;
        this.iotMonitorService = iotMonitorService;
        this.meterPointRepository = meterPointRepository;
        this.alarmLogRepository = alarmLogRepository;
        this.equipmentLedgerRepository = equipmentLedgerRepository;
        this.experienceRepository = experienceRepository;
        this.objectMapper = objectMapper;
    }

    // ==================== 会话历史管理 ====================

    @Transactional(readOnly = true)
    public List<AiChatSession> listSessions(String username) {
        return sessionRepository.findTop20ByUsernameOrderByUpdatedAtDescIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSessionMessages(String sessionKey) {
        List<AiChatMessage> list = messageRepository.findBySessionKeyOrderByIdAsc(sessionKey);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AiChatMessage m : list) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("role", m.getRole());
            row.put("content", m.getContent());
            row.put("engineMode", m.getEngineMode());
            row.put("modelUsed", m.getModelUsed());
            row.put("createdAt", m.getCreatedAt());
            if (StringUtils.hasText(m.getCitationsJson())) {
                try {
                    row.put("citations", objectMapper.readValue(m.getCitationsJson(), List.class));
                } catch (Exception ignored) {
                    row.put("citations", List.of());
                }
            } else {
                row.put("citations", List.of());
            }
            out.add(row);
        }
        return out;
    }

    @Transactional
    public void deleteSession(String sessionKey) {
        messageRepository.deleteBySessionKey(sessionKey);
        sessionRepository.findBySessionKey(sessionKey).ifPresent(sessionRepository::delete);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getQuickOptions() {
        List<Map<String, Object>> arPlans = arPlanRepository.findAll().stream()
                .filter(p -> !"PAID".equals(p.getArStatus()))
                .sorted(Comparator.comparing(ArPlan::getOverdueDays).reversed()
                        .thenComparing(ArPlan::getUnpaidAmount, Comparator.reverseOrder()))
                .map(p -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", p.getId());
                    m.put("arNo", p.getArNo());
                    m.put("customerName", p.getCustomerName());
                    m.put("contractNo", p.getContractNo());
                    m.put("stageName", p.getStageName());
                    m.put("unpaidAmount", p.getUnpaidAmount());
                    m.put("overdueDays", p.getOverdueDays());
                    m.put("arStatus", p.getArStatus());
                    return m;
                }).toList();

        List<Map<String, Object>> equipments = equipmentLedgerRepository.findAll().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("equipmentNo", e.getEquipmentNo());
                    m.put("equipmentName", e.getEquipmentName());
                    m.put("model", e.getModel());
                    m.put("customerName", e.getCustomerName());
                    return m;
                }).toList();

        return Map.of("arPlans", arPlans, "equipments", equipments);
    }

    // ==================== 功能 1：全域 RAG 经营智脑问答（同步 + 流式 SSE） ====================

    @Transactional
    public AiDtos.ChatResponse chat(String username, AiDtos.ChatRequest req) {
        String sessionKey = ensureSession(username, req.sessionKey(), req.message(), req.domain());
        AiBusinessContextService.GroundedContext ctx = contextService.buildContext(req.message(), req.domain());
        List<Map<String, String>> history = buildRecentHistory(sessionKey, req.message());

        saveMessage(sessionKey, "user", req.message().trim(), null, null, null);

        String sysPrompt = SYSTEM_COPILOT_PROMPT + "\n\n以下为系统数据库实时检索结果：\n" + ctx.contextText();
        LlmClientService.LlmCallResult llm = llmClient.complete(sysPrompt, history, 1200);

        String reply;
        String engineMode;
        String modelUsed;
        if (llm.liveLlm()) {
            reply = llm.content();
            engineMode = "LLM_LIVE";
            modelUsed = llm.modelUsed();
        } else {
            reply = buildLocalRagReply(req.message(), ctx);
            engineMode = "LOCAL_RAG";
            modelUsed = "CQPB-LocalRAG-v1";
        }

        saveMessage(sessionKey, "assistant", reply, engineMode, modelUsed, toJson(ctx.citations()));
        return new AiDtos.ChatResponse(
                sessionKey,
                reply,
                engineMode,
                modelUsed,
                llm.latencyMs(),
                ctx.citations(),
                ctx.followUps()
        );
    }

    public SseEmitter streamChat(String username, AiDtos.ChatRequest req) {
        SseEmitter emitter = new SseEmitter(90_000L);
        String sessionKey = ensureSession(username, req.sessionKey(), req.message(), req.domain());
        AiBusinessContextService.GroundedContext ctx = contextService.buildContext(req.message(), req.domain());
        List<Map<String, String>> history = buildRecentHistory(sessionKey, req.message());
        saveMessage(sessionKey, "user", req.message().trim(), null, null, null);

        CompletableFuture.runAsync(() -> {
            long start = System.currentTimeMillis();
            try {
                sendEvent(emitter, "meta", Map.of(
                        "sessionKey", sessionKey,
                        "intent", ctx.intent(),
                        "citations", ctx.citations(),
                        "followUps", ctx.followUps()
                ));

                String sysPrompt = SYSTEM_COPILOT_PROMPT + "\n\n以下为系统数据库实时检索结果：\n" + ctx.contextText();
                LlmClientService.LlmCallResult llm = llmClient.streamComplete(sysPrompt, history, 1400, delta -> {
                    sendEvent(emitter, "delta", Map.of("text", delta));
                });

                String finalText;
                String engineMode;
                String modelUsed;
                if (llm.liveLlm()) {
                    finalText = llm.content();
                    engineMode = "LLM_LIVE";
                    modelUsed = llm.modelUsed();
                } else {
                    finalText = buildLocalRagReply(req.message(), ctx);
                    engineMode = "LOCAL_RAG";
                    modelUsed = "CQPB-LocalRAG-v1";
                    // Chunked smooth streaming for local grounded engine
                    int chunkSize = 18;
                    for (int i = 0; i < finalText.length(); i += chunkSize) {
                        String part = finalText.substring(i, Math.min(finalText.length(), i + chunkSize));
                        sendEvent(emitter, "delta", Map.of("text", part));
                        Thread.sleep(16);
                    }
                }

                saveMessage(sessionKey, "assistant", finalText, engineMode, modelUsed, toJson(ctx.citations()));
                sendEvent(emitter, "done", Map.of(
                        "sessionKey", sessionKey,
                        "engineMode", engineMode,
                        "modelUsed", modelUsed,
                        "latencyMs", System.currentTimeMillis() - start,
                        "citations", ctx.citations(),
                        "followUps", ctx.followUps()
                ));
                emitter.complete();
            } catch (Exception ex) {
                try {
                    sendEvent(emitter, "error", Map.of("message", ex.getMessage() != null ? ex.getMessage() : "流式输出异常"));
                } catch (Exception ignored) {}
                emitter.complete();
            }
        });
        return emitter;
    }

    // ==================== 功能 2：智能泵型选型与呆滞降库匹配 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> recommendPumpAndStagnant(AiDtos.PumpSelectionRequest req) {
        long start = System.currentTimeMillis();
        List<BaseProduct> products = productRepository.findAll();
        List<StagnantItemStub> stagnants = stagnantRepository.findAll().stream()
                .filter(s -> "AVAILABLE".equals(s.getStatus())).toList();

        String q = (req.requirement() + " " + (req.industry() == null ? "" : req.industry())).toLowerCase();

        List<Map<String, Object>> scoredProducts = new ArrayList<>();
        for (BaseProduct p : products) {
            int score = 62;
            List<String> reasons = new ArrayList<>();
            String text = (p.getProductName() + " " + p.getModel() + " " + safe(p.getSpecParams()) + " " + safe(p.getRemark())).toLowerCase();

            for (String kw : List.of("锅炉", "给水", "核电", "除鳞", "注水", "化工", "多级", "离心", "往复", "高压", "高温", "成套", "海水", "冶金")) {
                if (q.contains(kw) && text.contains(kw)) {
                    score += 11;
                    reasons.add("工况关键词命中「" + kw + "」");
                }
            }
            if (req.maxBudgetWan() != null && req.maxBudgetWan() > 0 && p.getRefPrice() != null) {
                double refWan = p.getRefPrice().doubleValue() / 10000.0;
                if (refWan <= req.maxBudgetWan()) {
                    score += 10;
                    reasons.add(String.format("参考价 %.1f万 处于预算 %.1f万 内", refWan, req.maxBudgetWan()));
                } else {
                    score -= 8;
                    reasons.add(String.format("参考价 %.1f万 略高于预算，建议走分期或降库组合", refWan));
                }
            }
            if (reasons.isEmpty()) {
                reasons.add("工业重载通用水力平台，可按口径与扬程非标微调");
            }
            int finalScore = Math.max(45, Math.min(99, score));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("productCode", p.getProductCode());
            item.put("productName", p.getProductName());
            item.put("productType", p.getProductType());
            item.put("model", p.getModel());
            item.put("specParams", safe(p.getSpecParams()));
            item.put("refPrice", p.getRefPrice());
            item.put("deliveryCycle", safe(p.getDeliveryCycle()));
            item.put("matchScore", finalScore);
            item.put("reasons", reasons);
            scoredProducts.add(item);
        }
        scoredProducts.sort((a, b) -> Integer.compare((int) b.get("matchScore"), (int) a.get("matchScore")));
        List<Map<String, Object>> topProducts = scoredProducts.stream().limit(3).toList();

        // Score available stagnant items by 7 technical parameters & keywords
        List<Map<String, Object>> scoredStagnants = new ArrayList<>();
        for (StagnantItemStub s : stagnants) {
            int score = 58;
            List<String> reasons = new ArrayList<>();
            String text = (s.getName() + " " + s.getModel() + " " + s.getProductCategory() + " " + safe(s.getMaterial())).toLowerCase();
            for (String kw : List.of("锅炉", "给水", "核电", "除鳞", "注水", "化工", "多级", "离心", "往复", "叶轮", "泵体", "密封", "高压")) {
                if (q.contains(kw) && text.contains(kw)) {
                    score += 12;
                    reasons.add("品类/结构匹配「" + kw + "」");
                }
            }
            if (req.flowRate() != null && req.flowRate() > 0 && s.getFlowRate() != null && s.getFlowRate().doubleValue() > 0) {
                double diff = Math.abs(s.getFlowRate().doubleValue() - req.flowRate()) / req.flowRate();
                if (diff <= 0.25) {
                    score += 16;
                    reasons.add(String.format("流量 %.0f m³/h 接近目标 %.0f m³/h", s.getFlowRate().doubleValue(), req.flowRate()));
                }
            }
            if (req.headLift() != null && req.headLift() > 0 && s.getHeadLift() != null && s.getHeadLift().doubleValue() > 0) {
                double diff = Math.abs(s.getHeadLift().doubleValue() - req.headLift()) / req.headLift();
                if (diff <= 0.25) {
                    score += 16;
                    reasons.add(String.format("扬程 %.0f m 接近目标 %.0f m", s.getHeadLift().doubleValue(), req.headLift()));
                }
            }
            BigDecimal saving = (s.getOriginalPrice() != null ? s.getOriginalPrice() : BigDecimal.ZERO)
                    .subtract(s.getStagnantPrice() != null ? s.getStagnantPrice() : BigDecimal.ZERO)
                    .max(BigDecimal.ZERO);
            if (s.getStockAgeDays() != null && s.getStockAgeDays() >= 180) {
                score += 6;
                reasons.add("库龄 " + s.getStockAgeDays() + " 天，消纳可显著加速资金回笼");
            }
            if (reasons.isEmpty()) {
                reasons.add("现成呆滞可用件，可大幅缩短交货周期并让利报价");
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", s.getId());
            row.put("drawingNo", s.getDrawingNo());
            row.put("name", s.getName());
            row.put("model", s.getModel());
            row.put("productCategory", s.getProductCategory());
            row.put("qty", s.getQty());
            row.put("stockAgeDays", s.getStockAgeDays());
            row.put("flowRate", s.getFlowRate());
            row.put("headLift", s.getHeadLift());
            row.put("motorPower", s.getMotorPower());
            row.put("originalPrice", s.getOriginalPrice());
            row.put("stagnantPrice", s.getStagnantPrice());
            row.put("savingAmount", saving);
            row.put("matchScore", Math.max(45, Math.min(99, score)));
            row.put("reasons", reasons);
            scoredStagnants.add(row);
        }
        scoredStagnants.sort((a, b) -> Integer.compare((int) b.get("matchScore"), (int) a.get("matchScore")));
        List<Map<String, Object>> topStagnants = scoredStagnants.stream().limit(3).toList();

        // Build LLM prompt for tailored engineering & quoting synthesis
        StringBuilder promptCtx = new StringBuilder();
        promptCtx.append("客户工况需求：").append(req.requirement()).append("\n");
        if (req.flowRate() != null) promptCtx.append("目标流量：").append(req.flowRate()).append(" m³/h\n");
        if (req.headLift() != null) promptCtx.append("目标扬程：").append(req.headLift()).append(" m\n");
        if (req.maxBudgetWan() != null) promptCtx.append("预算上限：").append(req.maxBudgetWan()).append(" 万元\n");
        if (StringUtils.hasText(req.industry())) promptCtx.append("所属行业：").append(req.industry()).append("\n");
        promptCtx.append("\n【系统候选标准机型】\n");
        for (Map<String, Object> p : topProducts) {
            promptCtx.append(String.format("- %s (%s) | 型号:%s | 匹配度:%s%% | 参数:%s | 参考价:%s万 | 交期:%s\n",
                    p.get("productName"), p.get("productCode"), p.get("model"), p.get("matchScore"),
                    p.get("specParams"), AiBusinessContextService.toWan((BigDecimal) p.get("refPrice")), p.get("deliveryCycle")));
        }
        promptCtx.append("\n【系统候选呆滞可消纳库存】\n");
        for (Map<String, Object> s : topStagnants) {
            promptCtx.append(String.format("- 图号:%s | %s (%s) | 匹配度:%s%% | 流量:%s | 扬程:%s | 原价:%s万 -> 降库价:%s万（直省 %s万）\n",
                    s.get("drawingNo"), s.get("name"), s.get("model"), s.get("matchScore"),
                    s.get("flowRate"), s.get("headLift"),
                    AiBusinessContextService.toWan((BigDecimal) s.get("originalPrice")),
                    AiBusinessContextService.toWan((BigDecimal) s.get("stagnantPrice")),
                    AiBusinessContextService.toWan((BigDecimal) s.get("savingAmount"))));
        }

        String sysPrompt = """
                你是重庆水泵厂资深水力选型总工与售前报价专家。
                请基于候选标准机型和呆滞库存，输出一份专业、可直接用于客户技术交流与报价单的 Markdown 选型方案，包含：
                1. **首选机型与水力匹配结论**（说明选型依据与工况余量）
                2. **呆滞库存消纳与降本方案**（如何搭配呆滞件缩短交期、降低报价）
                3. **商务报价与投标风控建议**（交期、质保、备件打包策略）
                """;
        LlmClientService.LlmCallResult llm = llmClient.complete(sysPrompt, List.of(Map.of("role", "user", "content", promptCtx.toString())), 1100);

        String analysis = llm.liveLlm() ? llm.content() : buildLocalPumpSelectionReport(req, topProducts, topStagnants);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("engineMode", llm.liveLlm() ? "LLM_LIVE" : "LOCAL_RAG");
        out.put("modelUsed", llm.liveLlm() ? llm.modelUsed() : "CQPB-HydraulicMatcher-v1");
        out.put("latencyMs", System.currentTimeMillis() - start);
        out.put("recommendedProducts", topProducts);
        out.put("matchedStagnants", topStagnants);
        out.put("analysisMarkdown", analysis);
        return out;
    }

    // ==================== 功能 3A：经营决策 AI 复盘简报 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> generateBiBrief(AiDtos.BiBriefRequest req) {
        long start = System.currentTimeMillis();
        String area = StringUtils.hasText(req.areaName()) ? req.areaName() : "ALL";
        String dept = StringUtils.hasText(req.handlerDept()) ? req.handlerDept() : "ALL";
        Map<String, Object> bi = biAnalyticsService.buildFullAnalytics(area, dept);

        String sysPrompt = """
                你是重庆水泵厂经营分析总监与财务风控顾问。
                请基于输入的实时经营 BI 数据 JSON，输出一份面向公司管理层的 Markdown 经营诊断简报，严格包含：
                1. **经营总览定性判断**（签约、回款率、逾期率、履约率核心结论）
                2. **三大重点风险红灯**（具体点名账龄逾期、片区失衡或产线瓶颈数据）
                3. **未来 30 天行动清单**（分销售片区、财务应收、生产制造三条线给出可考核举措）
                """;
        String userPrompt = "筛选范围：片区=" + area + "，部门=" + dept
                + (StringUtils.hasText(req.focus()) ? "，重点关注=" + req.focus() : "")
                + "\n\n实时 BI 指标数据：\n" + toJson(bi);
        LlmClientService.LlmCallResult llm = llmClient.complete(sysPrompt, List.of(Map.of("role", "user", "content", userPrompt)), 1200);

        String report = llm.liveLlm() ? llm.content() : buildLocalBiBrief(area, dept, bi);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("engineMode", llm.liveLlm() ? "LLM_LIVE" : "LOCAL_RAG");
        out.put("modelUsed", llm.liveLlm() ? llm.modelUsed() : "CQPB-BiAdvisor-v1");
        out.put("latencyMs", System.currentTimeMillis() - start);
        out.put("kpis", bi.get("kpis"));
        out.put("briefMarkdown", report);
        out.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return out;
    }

    // ==================== 功能 3B：应收账款智能催收函与沟通话术 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> generateCollectionLetter(AiDtos.CollectionLetterRequest req) {
        long start = System.currentTimeMillis();
        ArPlan plan;
        if (req.planId() != null) {
            plan = arPlanRepository.findById(req.planId())
                    .orElseThrow(() -> new BusinessException(404, "应收计划不存在"));
        } else {
            plan = arPlanRepository.findAll().stream()
                    .filter(p -> !"PAID".equals(p.getArStatus()))
                    .max(Comparator.comparing(ArPlan::getOverdueDays).thenComparing(ArPlan::getUnpaidAmount))
                    .orElseThrow(() -> new BusinessException(404, "当前无待催收的应收账款计划"));
        }

        Contract contract = contractRepository.findById(plan.getContractId()).orElse(null);
        BaseCustomer customer = plan.getCustomerId() != null
                ? customerRepository.findById(plan.getCustomerId()).orElse(null)
                : customerRepository.findByCustomerName(plan.getCustomerName()).orElse(null);

        String tone = StringUtils.hasText(req.tone()) ? req.tone().toUpperCase() : (plan.getOverdueDays() > 30 ? "LEGAL" : plan.getOverdueDays() > 0 ? "FORMAL" : "FRIENDLY");
        String toneLabel = switch (tone) {
            case "LEGAL" -> "严肃法务预警函";
            case "FORMAL" -> "正式商务催款函";
            default -> "友好履约提醒函";
        };

        String ctxText = String.format("""
                催收语气等级：%s (%s)
                应收单号：%s
                客户名称：%s（信用等级：%s，累计欠款：%s 万元，行业：%s）
                关联合同：%s - %s（合同总额：%s 万元，付款方式：%s）
                当前阶段：第 %d 期 - %s
                应回款额：%s 万元 | 已收：%s 万元 | 未收余额：%s 万元
                约定到期日：%s | 当前逾期天数：%d 天 | 责任人：%s
                生成日期：%s
                """,
                toneLabel, tone, plan.getArNo(), plan.getCustomerName(),
                customer != null ? safe(customer.getCreditLevel()) : "A",
                customer != null ? AiBusinessContextService.toWan(customer.getDebtAmount()) : "-",
                customer != null ? safe(customer.getIndustry()) : "-",
                plan.getContractNo(), plan.getContractName(),
                contract != null ? AiBusinessContextService.toWan(contract.getTotalAmount()) : "-",
                contract != null ? safe(contract.getPayMethod()) : "按合同里程碑节点付款",
                plan.getStageNo(), plan.getStageName(),
                AiBusinessContextService.toWan(plan.getDueAmount()),
                AiBusinessContextService.toWan(plan.getPaidAmount()),
                AiBusinessContextService.toWan(plan.getUnpaidAmount()),
                plan.getDueDate(), plan.getOverdueDays(), safe(plan.getOwnerName()),
                LocalDate.now());

        String sysPrompt = """
                你是重庆水泵厂有限责任公司财务合规与应收账款管理专家。
                请根据应收计划明细与指定语气等级，生成：
                1. **正式函件正文**（抬头、事由、精确合同与金额明细、限期回款要求、重庆水泵厂落款）
                2. **销售/财务电话催收话术要点（3条）**（兼顾客户关系维护与回款落地）
                请严格使用输入中的真实合同号、金额与日期，不得虚构。
                """;
        LlmClientService.LlmCallResult llm = llmClient.complete(sysPrompt, List.of(Map.of("role", "user", "content", ctxText)), 1100);
        String letter = llm.liveLlm() ? llm.content() : buildLocalCollectionLetter(plan, contract, customer, tone, toneLabel);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("engineMode", llm.liveLlm() ? "LLM_LIVE" : "LOCAL_RAG");
        out.put("modelUsed", llm.liveLlm() ? llm.modelUsed() : "CQPB-ArCompliance-v1");
        out.put("latencyMs", System.currentTimeMillis() - start);
        out.put("tone", tone);
        out.put("toneLabel", toneLabel);
        out.put("planSummary", Map.of(
                "id", plan.getId(),
                "arNo", plan.getArNo(),
                "customerName", plan.getCustomerName(),
                "contractNo", plan.getContractNo(),
                "stageName", plan.getStageName(),
                "unpaidAmount", plan.getUnpaidAmount(),
                "overdueDays", plan.getOverdueDays(),
                "creditLevel", customer != null ? safe(customer.getCreditLevel()) : "A"
        ));
        out.put("letterMarkdown", letter);
        return out;
    }

    // ==================== 功能 4：IoT 设备大模型深度联合诊断与排故 SOP ====================

    @Transactional(readOnly = true)
    public Map<String, Object> diagnoseIotWithAi(AiDtos.IotAiDiagnoseRequest req) {
        long start = System.currentTimeMillis();
        String equipNo = StringUtils.hasText(req.equipmentNo()) ? req.equipmentNo().trim() : "ALL";
        Map<String, Object> ruleDiag = iotMonitorService.runExpertDiagnosis(equipNo);

        List<IotMeterPoint> points = !"ALL".equalsIgnoreCase(equipNo)
                ? meterPointRepository.findByEquipmentNoOrderByPointTypeAscIdAsc(equipNo)
                : meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();
        List<IotAlarmLog> recentAlarms = alarmLogRepository.findAllByOrderByAlarmTimeDescIdDesc().stream()
                .filter(a -> "ALL".equalsIgnoreCase(equipNo) || equipNo.equals(a.getEquipmentNo()))
                .limit(8).toList();
        List<AsEquipmentLedger> ledgers = equipmentLedgerRepository.findAll().stream()
                .filter(e -> "ALL".equalsIgnoreCase(equipNo) || equipNo.equals(e.getEquipmentNo()))
                .toList();
        List<AsExperience> exps = experienceRepository.findAll();

        StringBuilder ctx = new StringBuilder();
        ctx.append("诊断对象设备：").append(equipNo).append("\n");
        ctx.append("规则引擎初筛评分：").append(ruleDiag.get("healthScore")).append(" 分（").append(ruleDiag.get("healthLevel")).append("）\n");
        if (StringUtils.hasText(req.extraSymptom())) {
            ctx.append("现场运维补充现象：").append(req.extraSymptom()).append("\n");
        }
        ctx.append("\n【实时传感器与虚拟公式点位】\n");
        for (IotMeterPoint p : points) {
            ctx.append(String.format("- %s | %s (%s/%s) | 当前值:%s%s | 阈值:[%s~%s] | 告警:%s\n",
                    p.getEquipmentNo(), p.getMeterName(), p.getPointCode(), p.getMeterType(),
                    p.getLatestValue(), safe(p.getUnit()), p.getAlarmMin(), p.getAlarmMax(),
                    Boolean.TRUE.equals(p.getAlarmActive()) ? "超限!" : "正常"));
        }
        ctx.append("\n【近期越限报警日志】\n");
        for (IotAlarmLog a : recentAlarms) {
            ctx.append(String.format("- %s | %s %s = %s (%s, %s)\n",
                    a.getAlarmTime(), a.getEquipmentNo(), a.getMeterName(), a.getAlarmValue(), a.getThresholdDesc(), a.getAckStatus()));
        }
        ctx.append("\n【4S 设备台账】\n");
        for (AsEquipmentLedger eq : ledgers) {
            ctx.append(String.format("- %s | %s (%s) | 客户:%s | 质保至:%s | 备件配置:%s\n",
                    eq.getEquipmentNo(), eq.getEquipmentName(), eq.getModel(), eq.getCustomerName(),
                    eq.getWarrantyExpireDate(), safe(eq.getPartsConfigJson())));
        }
        ctx.append("\n【历史故障维修经验库】\n");
        for (AsExperience e : exps) {
            ctx.append(String.format("- [%s/%s] 故障:%s -> 方案:%s\n",
                    e.getDeviceType(), e.getCaseType(), e.getFaultSymptom(), e.getSolutionDetail()));
        }

        String sysPrompt = """
                你是重庆水泵厂工业泵组智能运维与旋转机械故障诊断总工程师。
                请对实时多传感器遥测数据、虚拟公式计算值、报警日志和历史维修经验进行跨参数联合推理，输出结构化 Markdown 深度诊断报告：
                1. **多参数联合根因推演**（综合温度、振动、压力、流量与扬程之间的物理因果链）
                2. **分级处置与现场排查 SOP**（明确是否需要立即降负荷/停机，按 1-2-3-4 给出排查步骤与验收标准）
                3. **建议携带备品备件与工单派发摘要**（便于一键转派售后 4S 工程师）
                """;
        LlmClientService.LlmCallResult llm = llmClient.complete(sysPrompt, List.of(Map.of("role", "user", "content", ctx.toString())), 1300);

        String diagnosisMd = llm.liveLlm() ? llm.content() : buildLocalIotDeepDiagnosis(equipNo, ruleDiag, points, recentAlarms, ledgers, exps, req.extraSymptom());
        String workOrderDraft = buildWorkOrderDraft(equipNo, ruleDiag, points, req.extraSymptom());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("engineMode", llm.liveLlm() ? "LLM_LIVE" : "LOCAL_RAG");
        out.put("modelUsed", llm.liveLlm() ? llm.modelUsed() : "CQPB-PumpDiag-v1");
        out.put("latencyMs", System.currentTimeMillis() - start);
        out.put("equipmentNo", equipNo);
        out.put("healthScore", ruleDiag.get("healthScore"));
        out.put("healthLevel", ruleDiag.get("healthLevel"));
        out.put("alarmPointCount", points.stream().filter(p -> Boolean.TRUE.equals(p.getAlarmActive())).count());
        out.put("diagnosisMarkdown", diagnosisMd);
        out.put("workOrderDraft", workOrderDraft);
        out.put("diagnosedAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return out;
    }

    // ==================== 本地业务增强推理引擎（无 Key / 断网零故障兜底） ====================

    private String buildLocalRagReply(String userQuery, AiBusinessContextService.GroundedContext ctx) {
        StringBuilder sb = new StringBuilder();
        switch (ctx.intent()) {
            case "AR" -> {
                List<ArPlan> overdue = arPlanRepository.findAll().stream()
                        .filter(p -> "OVERDUE".equals(p.getArStatus()))
                        .sorted(Comparator.comparing(ArPlan::getUnpaidAmount).reversed())
                        .toList();
                BigDecimal totalOverdue = overdue.stream().map(ArPlan::getUnpaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                sb.append("### 应收账款与逾期风险智能诊断\n\n");
                sb.append(String.format("当前系统共有 **%d 笔** 逾期应收计划，待收逾期总额 **%s 万元**。建议按「金额 × 逾期天数」矩阵分级催收：\n\n",
                        overdue.size(), AiBusinessContextService.toWan(totalOverdue)));
                int rank = 1;
                for (ArPlan p : overdue) {
                    String level = p.getOverdueDays() > 30 ? "高危·发函预警" : p.getOverdueDays() > 15 ? "中危·片区联催" : "关注·商务跟进";
                    sb.append(String.format("%d. **%s**（`%s` · %s）— 欠款 **%s 万元**，已逾期 **%d 天**，责任人 %s → **%s**\n",
                            rank++, p.getCustomerName(), p.getContractNo(), p.getStageName(),
                            AiBusinessContextService.toWan(p.getUnpaidAmount()), p.getOverdueDays(), p.getOwnerName(), level));
                }
                sb.append("\n**下一步建议**：可直接切换至「催收函生成」工作区，一键为上述逾期单据生成规范催款函及电话沟通话术。");
            }
            case "CONTRACT_BI" -> {
                Map<String, Object> bi = biAnalyticsService.buildFullAnalytics("ALL", "ALL");
                sb.append(buildLocalBiBrief("ALL", "ALL", bi));
            }
            case "IOT_SERVICE" -> {
                Map<String, Object> diag = iotMonitorService.runExpertDiagnosis("ALL");
                List<IotMeterPoint> points = meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();
                List<IotAlarmLog> alarms = alarmLogRepository.findAllByOrderByAlarmTimeDescIdDesc().stream().limit(6).toList();
                sb.append(buildLocalIotDeepDiagnosis("ALL", diag, points, alarms, equipmentLedgerRepository.findAll(), experienceRepository.findAll(), userQuery));
            }
            case "SALES_STOCK" -> {
                List<StagnantItemStub> avail = stagnantRepository.findAll().stream()
                        .filter(s -> "AVAILABLE".equals(s.getStatus())).toList();
                BigDecimal totalOrig = avail.stream().map(s -> s.getOriginalPrice() == null ? BigDecimal.ZERO : s.getOriginalPrice()).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal totalStag = avail.stream().map(s -> s.getStagnantPrice() == null ? BigDecimal.ZERO : s.getStagnantPrice()).reduce(BigDecimal.ZERO, BigDecimal::add);
                sb.append("### 售前商机与呆滞降库协同建议\n\n");
                sb.append(String.format("- 当前库内共有 **%d 项** 可消纳呆滞库存，原值 **%s 万元**，降库促销总价 **%s 万元**（潜在报价让利空间 **%s 万元**）。\n\n",
                        avail.size(), AiBusinessContextService.toWan(totalOrig), AiBusinessContextService.toWan(totalStag),
                        AiBusinessContextService.toWan(totalOrig.subtract(totalStag).max(BigDecimal.ZERO))));
                sb.append("**优先推荐消纳清单**：\n");
                for (StagnantItemStub s : avail.stream().limit(5).toList()) {
                    sb.append(String.format("- `%s` **%s（%s）**：数量 %d，账龄 %d 天，流量 %s m³/h / 扬程 %s m，降库价 **%s 万元**\n",
                            s.getDrawingNo(), s.getName(), s.getModel(), s.getQty(), s.getStockAgeDays(),
                            s.getFlowRate(), s.getHeadLift(), AiBusinessContextService.toWan(s.getStagnantPrice())));
                }
                sb.append("\n**建议操作**：前往「智能选型与降库」工作区输入客户目标流量/扬程/预算，系统将自动匹配最优机型与可消纳呆滞件。");
            }
            default -> {
                Map<String, Object> bi = biAnalyticsService.buildFullAnalytics("ALL", "ALL");
                @SuppressWarnings("unchecked")
                Map<String, Object> kpis = (Map<String, Object>) bi.get("kpis");
                long unacked = alarmLogRepository.countByAckStatus("UNACKED");
                long availStag = stagnantRepository.findAll().stream().filter(s -> "AVAILABLE".equals(s.getStatus())).count();
                sb.append("### 重庆水泵厂全域经营智能简报\n\n");
                sb.append("基于系统实时业务数据，为您汇总当前四大业务域核心态势：\n\n");
                sb.append(String.format("- **合同与财务**：在管合同 **%s 份**，签约总额 **%s 万元**，综合回款率 **%s%%**；其中逾期计划 **%s 笔**（**%s 万元**）需重点催收。\n",
                        kpis.get("contractCount"), AiBusinessContextService.toWan((BigDecimal) kpis.get("totalContractAmount")),
                        kpis.get("collectionRate"), kpis.get("overduePlanCount"), AiBusinessContextService.toWan((BigDecimal) kpis.get("overdueAmount"))));
                sb.append(String.format("- **生产履约**：全厂设计→装配五工序平均履约率 **%s%%**，审批通过率 **%s%%**。\n",
                        kpis.get("avgExecPercent"), kpis.get("approvalRate")));
                sb.append(String.format("- **售前与降库**：在册客户 **%d 家**、在途商机 **%d 个**，现有 **%d 项** 可用呆滞件待结合报价消纳。\n",
                        customerRepository.count(), oppRepository.count(), availStag));
                sb.append(String.format("- **售后与 IoT 运维**：当前有 **%d 条** 未确认越限报警，建议优先核查超限轴承温度/振动点位并安排 4S 预防性巡检。\n", unacked));
                sb.append("\n> 提示：如需启用云端大模型自由推理，点击右上角「模型配置」填入 DeepSeek / 通义千问 / 智谱 / 本地 Ollama 配置即可即时切换。");
            }
        }
        return sb.toString();
    }

    private String buildLocalPumpSelectionReport(AiDtos.PumpSelectionRequest req,
                                                 List<Map<String, Object>> products,
                                                 List<Map<String, Object>> stagnants) {
        StringBuilder sb = new StringBuilder();
        sb.append("### 智能水力选型与降库报价方案\n\n");
        sb.append("**1. 首选标准机型推荐**\n");
        if (!products.isEmpty()) {
            Map<String, Object> best = products.get(0);
            sb.append(String.format("- 优先推荐 **%s（型号 `%s`，匹配度 %s%%）**，核心规格：%s，参考价 **%s 万元**，标准交期 %s。\n",
                    best.get("productName"), best.get("model"), best.get("matchScore"),
                    best.get("specParams"), AiBusinessContextService.toWan((BigDecimal) best.get("refPrice")), best.get("deliveryCycle")));
            if (products.size() > 1) {
                Map<String, Object> alt = products.get(1);
                sb.append(String.format("- 备选对比方案：**%s（`%s`，匹配度 %s%%）**，参考价 **%s 万元**，可用于客户技术澄清阶梯报价。\n",
                        alt.get("productName"), alt.get("model"), alt.get("matchScore"),
                        AiBusinessContextService.toWan((BigDecimal) alt.get("refPrice"))));
            }
        }
        sb.append("\n**2. 呆滞库存消纳与降本建议**\n");
        if (!stagnants.isEmpty()) {
            Map<String, Object> topS = stagnants.get(0);
            sb.append(String.format("- 强烈建议优先搭配呆滞件 **`%s`（%s，匹配度 %s%%）**：原值 %s 万元，降库价仅 **%s 万元**，单件直接释放让利空间 **%s 万元**，且现货可缩短整机交付周期 15~30 天。\n",
                    topS.get("drawingNo"), topS.get("name"), topS.get("matchScore"),
                    AiBusinessContextService.toWan((BigDecimal) topS.get("originalPrice")),
                    AiBusinessContextService.toWan((BigDecimal) topS.get("stagnantPrice")),
                    AiBusinessContextService.toWan((BigDecimal) topS.get("savingAmount"))));
        } else {
            sb.append("- 当前无可直接复用的可用呆滞件，建议按标准排产周期核算成本。\n");
        }
        sb.append("\n**3. 商务报价与风控提示**\n");
        sb.append("- 建议采用「30% 预付款 + 40% 发货款 + 20% 调试款 + 10% 质保金」标准回款节奏，降低后期应收账龄风险。\n");
        sb.append("- 报价单中建议附带首年 4S 远程状态监测与易损件（机械密封/口环/轴承）备件包，提升中标综合得分。");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String buildLocalBiBrief(String area, String dept, Map<String, Object> bi) {
        Map<String, Object> kpis = (Map<String, Object>) bi.get("kpis");
        List<Map<String, Object>> areas = (List<Map<String, Object>>) bi.get("areaMetrics");
        List<Map<String, Object>> pipeline = (List<Map<String, Object>>) bi.get("execPipeline");

        String scopeText = ("ALL".equals(area) ? "全厂" : area) + " · " + ("ALL".equals(dept) ? "全部门" : dept);
        StringBuilder sb = new StringBuilder();
        sb.append("### 经营决策 AI 复盘简报（").append(scopeText).append("）\n\n");
        sb.append("**一、核心经营定性结论**\n");
        sb.append(String.format("- 统计范围内共有合同 **%s 份**，签约总额 **%s 万元**，已实现回款 **%s 万元**（综合回款率 **%s%%**），待收余额 **%s 万元**。\n",
                kpis.get("contractCount"), AiBusinessContextService.toWan((BigDecimal) kpis.get("totalContractAmount")),
                AiBusinessContextService.toWan((BigDecimal) kpis.get("totalPaidAmount")),
                kpis.get("collectionRate"), AiBusinessContextService.toWan((BigDecimal) kpis.get("totalUnpaidAmount"))));
        sb.append(String.format("- 生产五工序平均履约率 **%s%%**，四级审批合规率 **%s%%**，呆滞降库累计转化合同额 **%s 万元**。\n\n",
                kpis.get("avgExecPercent"), kpis.get("approvalRate"), AiBusinessContextService.toWan((BigDecimal) kpis.get("stagnantContribution"))));

        sb.append("**二、重点风险红灯预警**\n");
        sb.append(String.format("1. **逾期应收红灯**：当前存在 **%s 笔** 逾期计划，涉及金额 **%s 万元**，需财务总监与片区负责人联合挂牌督办。\n",
                kpis.get("overduePlanCount"), AiBusinessContextService.toWan((BigDecimal) kpis.get("overdueAmount"))));
        if (areas != null && !areas.isEmpty()) {
            Map<String, Object> slowest = areas.stream()
                    .min(Comparator.comparing(a -> (BigDecimal) a.get("collectionRate"))).orElse(areas.get(0));
            sb.append(String.format("2. **片区回款分化**：**%s** 当前回款率仅 **%s%%**（签约 %s 万元），明显低于全厂均值，建议复核该片区发货/验收单据签回进度。\n",
                    slowest.get("areaName"), slowest.get("collectionRate"), AiBusinessContextService.toWan((BigDecimal) slowest.get("totalAmount"))));
        }
        if (pipeline != null && !pipeline.isEmpty()) {
            Map<String, Object> bottleneck = pipeline.stream()
                    .min(Comparator.comparing(p -> ((Number) p.get("completionRate")).longValue())).orElse(pipeline.get(0));
            sb.append(String.format("3. **产线履约瓶颈**：五工序中 **「%s」** 环节综合完成率最低（**%s%%**），直接制约后续发货与节点回款。\n\n",
                    bottleneck.get("stage"), bottleneck.get("completionRate")));
        }

        sb.append("**三、未来 30 天重点行动清单**\n");
        sb.append("- **应收风控线**：对逾期超 15 天客户逐户下发正式催款函并锁定新发货审批；同步核对已发货未验收项目加快转回款。\n");
        sb.append("- **产销协同线**：针对瓶颈工序建立周例会排产调度机制，优先保障高回款比例重点合同按期装配交付。\n");
        sb.append("- **降库增效线**：要求新签报价单强制前置匹配呆滞库存七项参数，力争下月呆滞转化率再提升 15%。");
        return sb.toString();
    }

    private String buildLocalCollectionLetter(ArPlan plan, Contract contract, BaseCustomer customer, String tone, String toneLabel) {
        String unpaidWan = AiBusinessContextService.toWan(plan.getUnpaidAmount());
        String opening = switch (tone) {
            case "LEGAL" -> "贵司与我司签署之工业泵组供货合同款项已严重逾期，经多次书面及电话沟通仍未见付，现特发本《逾期账款最后催告函》：";
            case "FORMAL" -> "感谢贵司长期以来对重庆水泵厂有限责任公司的信任与支持。经核对双方财务往来账目，贵司尚有一笔到期合同款项未结算，特致函商请尽快安排支付：";
            default -> "感谢贵司对重庆水泵厂设备及服务的一贯支持！根据双方合同约定的付款节点，温馨提醒贵司关注以下即将到期/待结算款项：";
        };
        String deadline = switch (tone) {
            case "LEGAL" -> "请贵司务必于收到本函之日起 **5 个工作日内** 将上述欠款足额汇入我司指定对公账户；若逾期仍未履行，我司将按合同违约条款暂停相关 4S 质保/备件供应并保留通过法律途径追索本金及逾期违约金的权利。";
            case "FORMAL" -> "恳请贵司财务与采购部门协调，于 **7 个工作日内** 完成该笔款项支付审批并反馈付款水单，以便我司持续做好后续生产交付与 4S 运维保障。";
            default -> "如贵司已在走内部付款流程，烦请告知预计打款日期；若需我司补充开票、验收单据或技术资料，请随时联系对接人协助配合。";
        };
        return String.format("""
                ### %s

                **致：%s 财务部 / 采购部**

                %s

                | 项目 | 明细内容 |
                | :--- | :--- |
                | 合同编号与名称 | `%s` · %s |
                | 应收计划单号 | `%s`（第 %d 期 · %s） |
                | 约定付款日期 | %s（当前逾期 **%d 天**） |
                | 本期未付余额 | **¥%s 元（%s 万元）** |
                | 客户信用档案 | %s 级 |

                %s

                **落款**：重庆水泵厂有限责任公司 营销与财务结算中心  
                **对接人**：%s ｜ **日期**：%s

                ---

                #### 电话催收沟通话术要点
                1. **核实卡点**：开场先确认对方发票入账与现场验收签收状态，排除单据流转延误。
                2. **明确时间表**：针对未收余额 **%s 万元**，请对方明确具体排款批次与预计到账日，避免模糊回复。
                3. **联动服务筹码**：结合我司后续 4S 设备巡检/备件供应节奏推进回款闭环，并在系统登记催收跟进记录。
                """,
                toneLabel,
                plan.getCustomerName(),
                opening,
                plan.getContractNo(), plan.getContractName(),
                plan.getArNo(), plan.getStageNo(), plan.getStageName(),
                plan.getDueDate(), plan.getOverdueDays(),
                plan.getUnpaidAmount().setScale(2, RoundingMode.HALF_UP), unpaidWan,
                customer != null ? safe(customer.getCreditLevel()) : "A",
                deadline,
                safe(plan.getOwnerName()), LocalDate.now(),
                unpaidWan);
    }

    private String buildLocalIotDeepDiagnosis(String equipNo,
                                              Map<String, Object> ruleDiag,
                                              List<IotMeterPoint> points,
                                              List<IotAlarmLog> alarms,
                                              List<AsEquipmentLedger> ledgers,
                                              List<AsExperience> exps,
                                              String extraSymptom) {
        List<IotMeterPoint> badPoints = points.stream().filter(p -> Boolean.TRUE.equals(p.getAlarmActive())).toList();
        boolean tempBad = badPoints.stream().anyMatch(p -> "温度".equals(p.getMeterType()));
        boolean vibBad = badPoints.stream().anyMatch(p -> "振动".equals(p.getMeterType()));
        boolean pressBad = badPoints.stream().anyMatch(p -> "压力".equals(p.getMeterType()));

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("### IoT 泵组深度联合诊断报告（对象：`%s`）\n\n", equipNo));
        sb.append(String.format("**综合健康评分**：**%s / 100**（%s） ｜ 超限点位：**%d 个** ｜ 近期报警：**%d 条**\n\n",
                ruleDiag.get("healthScore"), ruleDiag.get("healthLevel"), badPoints.size(), alarms.size()));

        sb.append("**一、多参数联合根因推演**\n");
        if (tempBad && vibBad) {
            sb.append("- **高危耦合特征（温升 + 振动并发）**：轴承/密封腔温度与机械振动同步超限，高度指向 **转子动平衡偏移引发轴承过载磨损** 或 **轴向推力平衡盘干磨卡涩**，持续运行存在抱轴与机械密封击穿风险。\n");
        } else if (tempBad) {
            sb.append("- **热负荷异常特征**：轴承/密封温升单独越限，优先排查润滑油油质劣化、冷却水回水压差不足或机械密封冲洗液中断。\n");
        } else if (vibBad) {
            sb.append("- **机械动力学异常特征**：振动烈度超标而温升暂稳，重点指向联轴器对中超差、地脚螺栓松动或入口汽蚀引起的水力脉动冲击。\n");
        } else if (pressBad) {
            sb.append("- **水力性能异常特征**：进出口压差/扬程偏离高效区，可能存在入口滤网堵塞、口环间隙磨大或最小流量回流阀卡滞。\n");
        } else {
            sb.append("- **多维工况平稳**：当前流量、压力、温度与振动烈度均运行在设计高效区，未见耦合性故障征兆。\n");
        }
        if (StringUtils.hasText(extraSymptom)) {
            sb.append("- **结合现场补充现象**：「").append(extraSymptom).append("」— 建议现场同步使用红外测温仪与便携式频谱分析仪复核 1X/2X 转频分量。\n");
        }

        sb.append("\n**二、分级处置与现场排查 SOP**\n");
        if (badPoints.size() >= 2) {
            sb.append("1. **立即降负荷/切换备用泵**：双参数越限达到停机预警线，严禁带病满载运行。\n");
        } else {
            sb.append("1. **加密监测频率**：保持 5 分钟级趋势采样，核对虚拟扬程/效率曲线是否同步下滑。\n");
        }
        sb.append("2. **润滑与冷却回路检查**：复测轴承箱油位/油温及冷却水进出水压差（目标 ≥ 0.15 MPa）。\n");
        sb.append("3. **对中与紧固复核**：停机盘车检查转子有无摩擦异响，激光复测联轴器径向/端面跳动（≤ 0.05 mm）。\n");
        sb.append("4. **验收标准**：复位试运行 30 分钟，轴承温度回落至阈值内且振动烈度稳定 ≤ 4.5 mm/s 后确认销警。\n");

        sb.append("\n**三、关联历史经验与建议备件**\n");
        exps.stream().limit(2).forEach(e -> sb.append(String.format("- 参考案例 **[%s · %s]**：%s → %s\n",
                e.getDeviceType(), e.getCaseType(), e.getFaultSymptom(), e.getSolutionDetail())));
        if (!ledgers.isEmpty()) {
            AsEquipmentLedger eq = ledgers.get(0);
            sb.append(String.format("- **建议携带备件**（参考 4S 台账 `%s`）：机械密封总成、SKF/NSK 推力轴承备件、口环及 O 型密封圈套装（质保到期：%s）。",
                    eq.getEquipmentNo(), eq.getWarrantyExpireDate()));
        }
        return sb.toString();
    }

    private String buildWorkOrderDraft(String equipNo, Map<String, Object> ruleDiag, List<IotMeterPoint> points, String extraSymptom) {
        List<String> bads = points.stream()
                .filter(p -> Boolean.TRUE.equals(p.getAlarmActive()))
                .map(p -> p.getMeterName() + "=" + p.getLatestValue() + safe(p.getUnit()))
                .toList();
        String anomaly = bads.isEmpty() ? "例行预防性点检与水力效率复测" : "监测点位超限：" + String.join("、", bads);
        return String.format("【AI诊断转派】设备 %s 当前健康评分 %s 分（%s）。%s。%s请4S服务工程师携带便携测振仪、机械密封及轴承备件到场复核并闭环销警。",
                equipNo, ruleDiag.get("healthScore"), ruleDiag.get("healthLevel"), anomaly,
                StringUtils.hasText(extraSymptom) ? "现场现象：" + extraSymptom + "。" : "");
    }

    // ==================== 内部持久化与流式工具 ====================

    @Transactional
    protected String ensureSession(String username, String sessionKey, String firstMessage, String domain) {
        if (StringUtils.hasText(sessionKey)) {
            Optional<AiChatSession> existing = sessionRepository.findBySessionKey(sessionKey.trim());
            if (existing.isPresent()) {
                return existing.get().getSessionKey();
            }
        }
        String newKey = "AI-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        AiChatSession s = new AiChatSession();
        s.setSessionKey(newKey);
        s.setUsername(StringUtils.hasText(username) ? username : "admin");
        String cleanTitle = firstMessage.trim().replaceAll("\\s+", " ");
        s.setTitle(cleanTitle.length() > 26 ? cleanTitle.substring(0, 26) + "…" : cleanTitle);
        s.setDomain(StringUtils.hasText(domain) ? domain.toUpperCase() : "ALL");
        sessionRepository.save(s);
        return newKey;
    }

    private List<Map<String, String>> buildRecentHistory(String sessionKey, String currentMsg) {
        List<AiChatMessage> prev = messageRepository.findBySessionKeyOrderByIdAsc(sessionKey);
        int startIdx = Math.max(0, prev.size() - 6);
        List<Map<String, String>> list = new ArrayList<>();
        for (int i = startIdx; i < prev.size(); i++) {
            AiChatMessage m = prev.get(i);
            list.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }
        list.add(Map.of("role", "user", "content", currentMsg.trim()));
        return list;
    }

    @Transactional
    protected void saveMessage(String sessionKey, String role, String content, String engineMode, String modelUsed, String citationsJson) {
        AiChatMessage m = new AiChatMessage();
        m.setSessionKey(sessionKey);
        m.setRole(role);
        m.setContent(content);
        m.setEngineMode(engineMode);
        m.setModelUsed(modelUsed);
        m.setCitationsJson(citationsJson);
        messageRepository.save(m);
    }

    private void sendEvent(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(objectMapper.writeValueAsString(data)));
        } catch (Exception ignored) {}
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String safe(String v) {
        return v == null || v.isBlank() ? "-" : v;
    }
}
