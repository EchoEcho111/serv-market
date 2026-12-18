package com.cqpb.servmarket.member4.service;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.entity.ContractItem;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AfterSalesOrderService {

    private static final Set<String> LEADER_ROLES = Set.of("ADMIN", "AREA_MGR", "DEPT_MGR", "EXEC_LEAD", "CFO");

    private final AsServiceOrderRepository orderRepository;
    private final AsServiceTrackRepository trackRepository;
    private final AsReturnPumpRepository returnPumpRepository;
    private final AsEquipmentLedgerRepository equipmentRepository;
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final StagnantItemStubRepository stagnantRepository;
    private final SysUserRepository userRepository;

    public AfterSalesOrderService(AsServiceOrderRepository orderRepository,
                                  AsServiceTrackRepository trackRepository,
                                  AsReturnPumpRepository returnPumpRepository,
                                  AsEquipmentLedgerRepository equipmentRepository,
                                  ContractRepository contractRepository,
                                  ArPlanRepository arPlanRepository,
                                  StagnantItemStubRepository stagnantRepository,
                                  SysUserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.trackRepository = trackRepository;
        this.returnPumpRepository = returnPumpRepository;
        this.equipmentRepository = equipmentRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
        this.stagnantRepository = stagnantRepository;
        this.userRepository = userRepository;
    }

    // ==================== 4.6.1 & 4.6.4 售后工单7态流转 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchOrders(String keyword, String serviceType, String status, Long customerId, String roleCode) {
        Specification<AsServiceOrder> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (customerId != null) {
                ps.add(cb.equal(root.get("customerId"), customerId));
            }
            if (StringUtils.hasText(serviceType) && !"ALL".equalsIgnoreCase(serviceType)) {
                ps.add(cb.equal(root.get("serviceType"), serviceType));
            }
            if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("orderNo")), lk),
                        cb.like(cb.lower(root.get("contractNo")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk),
                        cb.like(cb.lower(root.get("requestDesc")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<AsServiceOrder> list = orderRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "serviceTime", "id"));
        List<Map<String, Object>> records = list.stream().map(o -> toOrderSummary(o, false)).toList();

        List<AsServiceOrder> all = orderRepository.findAll();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", all.size());
        stats.put("auditingCount", all.stream().filter(o -> "AUDITING".equals(o.getStatus())).count());
        stats.put("activeCount", all.stream().filter(o -> Set.of("ASSIGNED", "PROCESSING").contains(o.getStatus())).count());
        stats.put("waitConfirmCount", all.stream().filter(o -> "DONE_WAIT_CONFIRM".equals(o.getStatus())).count());
        stats.put("evaluatingCount", all.stream().filter(o -> "EVALUATING".equals(o.getStatus())).count());
        stats.put("closedCount", all.stream().filter(o -> "CLOSED".equals(o.getStatus())).count());
        stats.put("canAuditOrConfirm", LEADER_ROLES.contains(roleCode));

        return Map.of("records", records, "stats", stats);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetail(Long id) {
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        return toOrderSummary(o, true);
    }

    /**
     * 4.6.1 新建售后单：
     * - 自动关联成员3合同信息（业主单位、合同名称、片区）
     * - 若选择“无偿三包(WARRANTY)” → 自动进入 AUDITING(三包费用审批中)，审批前禁止派单执行
     * - 其他类型(FAULT/INSTALL/PAID) → 可直接指派受理人进入 ASSIGNED
     */
    @Transactional
    public Map<String, Object> createOrder(AfterSalesDtos.OrderCreateRequest req, SysUser creator) {
        AsServiceOrder o = new AsServiceOrder();
        long seq = orderRepository.count() + 1;
        String orderNo;
        do {
            orderNo = "SH-2026-" + String.format("%03d", seq++);
        } while (orderRepository.existsByOrderNo(orderNo));
        o.setOrderNo(orderNo);

        String type = req.serviceType().trim().toUpperCase();
        if (!Set.of("FAULT", "INSTALL", "PAID", "WARRANTY").contains(type)) {
            throw new BusinessException("非法售后类型，应为FAULT/INSTALL/PAID/WARRANTY");
        }
        o.setServiceType(type);

        // 联调成员3主合同自动带出客户与合同信息
        Contract linkedContract = null;
        if (req.contractId() != null) {
            linkedContract = contractRepository.findById(req.contractId()).orElse(null);
        } else if (StringUtils.hasText(req.contractNo())) {
            linkedContract = contractRepository.findByContractNo(req.contractNo().trim()).orElse(null);
        }

        if (linkedContract != null) {
            o.setContractId(linkedContract.getId());
            o.setContractNo(linkedContract.getContractNo());
            o.setContractName(linkedContract.getProjectName());
            o.setCustomerId(linkedContract.getCustomerId());
            o.setCustomerName(linkedContract.getCustomerName());
            o.setRegion(StringUtils.hasText(req.region()) ? req.region().trim() : linkedContract.getAreaName());
        } else {
            if (!StringUtils.hasText(req.customerName())) {
                throw new BusinessException("未关联合同时必须填写客户单位名称");
            }
            o.setContractNo(req.contractNo());
            o.setCustomerName(req.customerName().trim());
            o.setRegion(StringUtils.hasText(req.region()) ? req.region().trim() : "西南片区");
        }

        o.setServiceTime(req.serviceTime() != null ? req.serviceTime() : LocalDate.now());
        o.setRequestDesc(req.requestDesc().trim());
        o.setPlanFileName(req.planFileName());
        o.setPlanStoredName(req.planStoredName());
        o.setPartsFileName(req.partsFileName());
        o.setPartsStoredName(req.partsStoredName());
        o.setCreatorName(creator.getRealName());
        o.setRemark(req.remark());

        if ("WARRANTY".equals(type)) {
            o.setAuditStatus("PENDING");
            o.setStatus("AUDITING");
        } else {
            o.setAuditStatus("NOT_REQUIRED");
            if (StringUtils.hasText(req.assigneeUsername())) {
                SysUser handler = userRepository.findByUsername(req.assigneeUsername().trim())
                        .orElseThrow(() -> new BusinessException("受理人员账号不存在：" + req.assigneeUsername()));
                o.setAssigneeUsername(handler.getUsername());
                o.setAssigneeName(handler.getRealName());
                o.setStatus("ASSIGNED");
            } else {
                o.setStatus("DRAFT");
            }
        }
        o = orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    @Transactional
    public Map<String, Object> auditWarranty(Long id, AfterSalesDtos.WarrantyAuditRequest req, SysUser auditor) {
        if (!LEADER_ROLES.contains(auditor.getRoleCode())) {
            throw new BusinessException(403, "仅片区/部门/公司领导有权审批无偿三包费用");
        }
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if (!"AUDITING".equals(o.getStatus())) {
            throw new BusinessException("仅待三包审核状态的工单可执行审批");
        }
        String act = req.action().trim().toUpperCase();
        o.setAuditorName(auditor.getRealName());
        o.setAuditTime(LocalDateTime.now());
        if ("APPROVE".equals(act)) {
            o.setAuditStatus("APPROVED");
            o.setAuditOpinion(StringUtils.hasText(req.opinion()) ? req.opinion().trim() : "核验处于质保期内，准予无偿三包服务并派工");
            o.setStatus("DRAFT"); // 审核通过后进入可派工状态
        } else if ("REJECT".equals(act)) {
            o.setAuditStatus("REJECTED");
            o.setAuditOpinion(StringUtils.hasText(req.opinion()) ? req.opinion().trim() : "不符合无偿三包条件，建议转有偿售后");
            o.setStatus("CLOSED");
        } else {
            throw new BusinessException("非法审批动作");
        }
        orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    @Transactional
    public Map<String, Object> assignHandler(Long id, AfterSalesDtos.AssignHandlerRequest req) {
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if ("AUDITING".equals(o.getStatus()) || ("WARRANTY".equals(o.getServiceType()) && !"APPROVED".equals(o.getAuditStatus()))) {
            throw new BusinessException("无偿三包工单尚未通过费用审核，禁止直接派单执行！");
        }
        if ("CLOSED".equals(o.getStatus()) || "EVALUATING".equals(o.getStatus())) {
            throw new BusinessException("当前工单已完成，不可重新指派受理人");
        }
        SysUser handler = userRepository.findByUsername(req.assigneeUsername().trim())
                .orElseThrow(() -> new BusinessException("受理人员账号不存在：" + req.assigneeUsername()));
        o.setAssigneeUsername(handler.getUsername());
        o.setAssigneeName(handler.getRealName());
        o.setStatus("ASSIGNED");
        orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    @Transactional
    public Map<String, Object> addTrack(Long id, AfterSalesDtos.TrackCreateRequest req, SysUser operator) {
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if (!Set.of("ASSIGNED", "PROCESSING").contains(o.getStatus())) {
            throw new BusinessException("仅已派单或处理中工单可追加现场执行跟踪记录");
        }
        AsServiceTrack t = new AsServiceTrack();
        t.setOrderId(id);
        t.setEquipmentNo(StringUtils.hasText(req.equipmentNo()) ? req.equipmentNo().trim() : o.getEquipmentNo());
        t.setHandlerName(operator.getRealName());
        t.setTrackTime(LocalDateTime.now());
        t.setFaultReason(req.faultReason().trim());
        t.setSolution(req.solution().trim());
        t.setReplacedParts(req.replacedParts());
        boolean ext = Boolean.TRUE.equals(req.externalPart());
        t.setExternalPart(ext);
        if (ext) {
            if (!StringUtils.hasText(req.externalVendor())) {
                throw new BusinessException("涉及外供零件故障时必须登记外供厂家，用于4S质量追溯");
            }
            t.setExternalVendor(req.externalVendor().trim());
            t.setExternalModel(req.externalModel());
        }
        t.setAttachmentName(req.attachmentName());
        t.setAttachmentStoredName(req.attachmentStoredName());
        trackRepository.save(t);

        o.setStatus("PROCESSING");
        orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    /**
     * 4.6.4.1 售后完工提交：必选具体设备编号，将履历回写至该设备并通知片区领导确认分配回访
     */
    @Transactional
    public Map<String, Object> completeOrder(Long id, AfterSalesDtos.CompleteOrderRequest req) {
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if (!Set.of("ASSIGNED", "PROCESSING").contains(o.getStatus())) {
            throw new BusinessException("仅执行中工单可提交完工");
        }
        String eqNo = req.equipmentNo().trim();
        o.setEquipmentNo(eqNo);
        o.setCompletedTime(LocalDateTime.now());
        o.setStatus("DONE_WAIT_CONFIRM");
        if (StringUtils.hasText(req.finalNote())) {
            o.setRemark(req.finalNote().trim());
        }
        orderRepository.save(o);

        // 将本工单全部历史跟踪记录补齐 equipmentNo，自动归档至 4S 设备维修履历
        List<AsServiceTrack> tracks = trackRepository.findByOrderIdOrderByTrackTimeDescIdDesc(id);
        for (AsServiceTrack t : tracks) {
            if (!StringUtils.hasText(t.getEquipmentNo())) {
                t.setEquipmentNo(eqNo);
                trackRepository.save(t);
            }
        }
        return toOrderSummary(o, true);
    }

    /**
     * 4.6.4.2 片区领导确认完工并指派销售员执行客户满意度回访
     */
    @Transactional
    public Map<String, Object> assignEvaluator(Long id, AfterSalesDtos.AssignEvaluatorRequest req, SysUser leader) {
        if (!LEADER_ROLES.contains(leader.getRoleCode())) {
            throw new BusinessException(403, "仅片区/部门/公司领导可确认完工并指派回访销售员");
        }
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if (!"DONE_WAIT_CONFIRM".equals(o.getStatus())) {
            throw new BusinessException("仅待领导确认完工的工单可分配回访人员");
        }
        SysUser sales = userRepository.findByUsername(req.evaluatorUsername().trim())
                .orElseThrow(() -> new BusinessException("回访人员账号不存在：" + req.evaluatorUsername()));
        o.setEvaluatorUsername(sales.getUsername());
        o.setEvaluatorName(sales.getRealName());
        o.setStatus("EVALUATING");
        orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    /**
     * 4.6.4.2 销售员录入客户回访评价并保存 → 工单自动置为已关闭(CLOSED)
     */
    @Transactional
    public Map<String, Object> submitEvaluation(Long id, AfterSalesDtos.EvaluateOrderRequest req) {
        AsServiceOrder o = orderRepository.findById(id).orElseThrow(() -> new BusinessException(404, "售后工单不存在"));
        if (!"EVALUATING".equals(o.getStatus())) {
            throw new BusinessException("仅待回访评价状态的工单可提交评价");
        }
        o.setEvalScore(req.evalScore());
        o.setEvalLevel(req.evalLevel().trim());
        o.setEvalRemark(req.evalRemark());
        o.setEvalTime(LocalDateTime.now());
        o.setStatus("CLOSED");
        orderRepository.save(o);
        return toOrderSummary(o, true);
    }

    // ==================== 4.6.2 返厂泵 & 4.6.3 维修进度查询 ====================

    @Transactional(readOnly = true)
    public List<AsReturnPump> searchReturnPumps(String keyword, String repairType) {
        Specification<AsReturnPump> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(repairType) && !"ALL".equalsIgnoreCase(repairType)) {
                ps.add(cb.equal(root.get("repairType"), repairType));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("contractNo")), lk),
                        cb.like(cb.lower(root.get("contractName")), lk),
                        cb.like(cb.lower(root.get("pumpName")), lk),
                        cb.like(cb.lower(root.get("pumpModel")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return returnPumpRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "returnTime", "id"));
    }

    @Transactional
    public AsReturnPump saveReturnPump(Long id, AfterSalesDtos.ReturnPumpSaveRequest req) {
        AsReturnPump rp = id != null
                ? returnPumpRepository.findById(id).orElseThrow(() -> new BusinessException(404, "返厂泵记录不存在"))
                : new AsReturnPump();
        rp.setContractNo(req.contractNo().trim());
        rp.setContractName(req.contractName().trim());
        rp.setCustomerName(req.customerName().trim());
        rp.setPumpName(req.pumpName().trim());
        rp.setPumpModel(req.pumpModel().trim());
        rp.setReturnTime(req.returnTime() != null ? req.returnTime() : LocalDate.now());
        rp.setRepairType(StringUtils.hasText(req.repairType()) ? req.repairType() : "三包");
        rp.setPlanInfo(req.planInfo());
        rp.setAssemblyTime(req.assemblyTime());
        rp.setExpectedShipTime(req.expectedShipTime());
        rp.setProgressStage(StringUtils.hasText(req.progressStage()) ? req.progressStage() : "拆解检测");
        rp.setProgressPercent(req.progressPercent() != null ? req.progressPercent() : 25);
        rp.setPartsFileName(req.partsFileName());
        rp.setTeardownFileName(req.teardownFileName());
        rp.setRemark(req.remark());
        return returnPumpRepository.save(rp);
    }

    // ==================== 4.6.5 维修泵合同配置透视 & 4.6.6 质保外零件呆滞降库推荐 ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listContractsForAfterSales() {
        return contractRepository.findAllByOrderByIdDesc().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("contractNo", c.getContractNo());
            m.put("projectName", c.getProjectName());
            m.put("customerId", c.getCustomerId());
            m.put("customerName", c.getCustomerName());
            m.put("areaName", c.getAreaName());
            m.put("totalAmount", c.getTotalAmount());
            m.put("paidAmount", c.getPaidAmount());
            m.put("deliveryDate", c.getDeliveryDate());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getContractPumpDetail(String contractNo) {
        Contract con = contractRepository.findByContractNo(contractNo.trim())
                .orElseThrow(() -> new BusinessException(404, "未找到合同编号：" + contractNo));
        List<Map<String, Object>> items = con.getItems().stream().map(this::toContractItemMap).toList();
        List<Map<String, Object>> payments = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(con.getId()).stream().map(p -> {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("arNo", p.getArNo());
            pm.put("stageName", p.getStageName());
            pm.put("dueAmount", p.getDueAmount());
            pm.put("paidAmount", p.getPaidAmount());
            pm.put("dueDate", p.getDueDate());
            pm.put("arStatus", p.getArStatus());
            return pm;
        }).toList();
        List<AsEquipmentLedger> equipments = equipmentRepository.findByContractNoOrderByEquipmentNoAsc(con.getContractNo());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("contractNo", con.getContractNo());
        res.put("projectName", con.getProjectName());
        res.put("customerName", con.getCustomerName());
        res.put("areaName", con.getAreaName());
        res.put("totalAmount", con.getTotalAmount());
        res.put("paidAmount", con.getPaidAmount());
        res.put("payMethod", con.getPayMethod());
        res.put("signDate", con.getSignDate());
        res.put("deliveryDate", con.getDeliveryDate());
        res.put("items", items);
        res.put("payments", payments);
        res.put("equipments", equipments);
        return res;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> recommendStagnantParts(String keyword, boolean outOfWarranty) {
        List<StagnantItemStub> all = stagnantRepository.findAll();
        String lk = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : "";
        return all.stream()
                .filter(s -> !"USED".equals(s.getStatus()))
                .filter(s -> lk.isEmpty()
                        || s.getDrawingNo().toLowerCase().contains(lk)
                        || s.getName().toLowerCase().contains(lk)
                        || s.getModel().toLowerCase().contains(lk)
                        || (s.getMaterial() != null && s.getMaterial().toLowerCase().contains(lk)))
                .map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", s.getId());
                    m.put("drawingNo", s.getDrawingNo());
                    m.put("name", s.getName());
                    m.put("model", s.getModel());
                    m.put("productCategory", s.getProductCategory());
                    m.put("material", s.getMaterial());
                    m.put("stockAgeDays", s.getStockAgeDays());
                    m.put("stagnantPrice", s.getStagnantPrice());
                    m.put("status", s.getStatus());
                    m.put("recommendedReason", outOfWarranty
                            ? "质保期外优先推荐呆滞库现货替代，交货期由35天缩短至3天"
                            : "质保期内可作为紧急备件调拨（预计2日内到货）");
                    m.put("expectedArrivalDays", outOfWarranty ? 3 : 2);
                    return m;
                }).toList();
    }

    @Transactional
    public StagnantItemStub consumeStagnantPart(Long stagnantId, String orderNo) {
        StagnantItemStub st = stagnantRepository.findById(stagnantId)
                .orElseThrow(() -> new BusinessException(404, "呆滞备件不存在"));
        if ("USED".equals(st.getStatus())) {
            throw new BusinessException("该呆滞备件已被消耗出库，不可重复领用");
        }
        st.setStatus("USED");
        st.setContractNo(StringUtils.hasText(orderNo) ? orderNo.trim() : "AFTER-SALES");
        return stagnantRepository.save(st);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAfterSalesStats() {
        List<AsServiceOrder> all = orderRepository.findAll();
        Map<String, Long> byType = new LinkedHashMap<>();
        byType.put("故障处理", all.stream().filter(o -> "FAULT".equals(o.getServiceType())).count());
        byType.put("安装调试", all.stream().filter(o -> "INSTALL".equals(o.getServiceType())).count());
        byType.put("有偿售后", all.stream().filter(o -> "PAID".equals(o.getServiceType())).count());
        byType.put("无偿三包", all.stream().filter(o -> "WARRANTY".equals(o.getServiceType())).count());
        double avgScore = all.stream().filter(o -> o.getEvalScore() != null).mapToInt(AsServiceOrder::getEvalScore).average().orElse(4.8);
        return Map.of(
                "totalOrders", all.size(),
                "closedOrders", all.stream().filter(o -> "CLOSED".equals(o.getStatus())).count(),
                "avgSatisfaction", Math.round(avgScore * 10.0) / 10.0,
                "byServiceType", byType
        );
    }

    private Map<String, Object> toContractItemMap(ContractItem it) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", it.getId());
        m.put("productCode", it.getProductModel());
        m.put("productName", it.getProductName());
        m.put("productCategory", it.getProductCategory());
        m.put("modelType", it.getSubCategory() != null ? it.getSubCategory() : it.getItemType());
        m.put("quantity", it.getQuantity());
        m.put("unitPrice", it.getUnitPrice());
        m.put("stagnant", it.getStagnant());
        return m;
    }

    private Map<String, Object> toOrderSummary(AsServiceOrder o, boolean includeTracks) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("serviceType", o.getServiceType());
        m.put("contractId", o.getContractId());
        m.put("contractNo", o.getContractNo());
        m.put("contractName", o.getContractName());
        m.put("customerId", o.getCustomerId());
        m.put("customerName", o.getCustomerName());
        m.put("region", o.getRegion());
        m.put("serviceTime", o.getServiceTime());
        m.put("requestDesc", o.getRequestDesc());
        m.put("planFileName", o.getPlanFileName());
        m.put("planStoredName", o.getPlanStoredName());
        m.put("partsFileName", o.getPartsFileName());
        m.put("partsStoredName", o.getPartsStoredName());
        m.put("auditStatus", o.getAuditStatus());
        m.put("auditorName", o.getAuditorName());
        m.put("auditOpinion", o.getAuditOpinion());
        m.put("auditTime", o.getAuditTime());
        m.put("status", o.getStatus());
        m.put("assigneeUsername", o.getAssigneeUsername());
        m.put("assigneeName", o.getAssigneeName());
        m.put("equipmentNo", o.getEquipmentNo());
        m.put("completedTime", o.getCompletedTime());
        m.put("evaluatorUsername", o.getEvaluatorUsername());
        m.put("evaluatorName", o.getEvaluatorName());
        m.put("evalScore", o.getEvalScore());
        m.put("evalLevel", o.getEvalLevel());
        m.put("evalRemark", o.getEvalRemark());
        m.put("evalTime", o.getEvalTime());
        m.put("creatorName", o.getCreatorName());
        m.put("remark", o.getRemark());
        m.put("trackCount", trackRepository.countByOrderId(o.getId()));
        if (includeTracks) {
            m.put("tracks", trackRepository.findByOrderIdOrderByTrackTimeDescIdDesc(o.getId()));
            List<AsEquipmentLedger> eqs = StringUtils.hasText(o.getContractNo())
                    ? equipmentRepository.findByContractNoOrderByEquipmentNoAsc(o.getContractNo())
                    : equipmentRepository.findAll();
            m.put("candidateEquipments", eqs);
        }
        return m;
    }
}
