package com.cqpb.servmarket.member4.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class FourSService {

    private final AsEquipmentLedgerRepository equipmentRepository;
    private final AsMaintPlanRepository maintPlanRepository;
    private final AsExperienceRepository experienceRepository;
    private final AsServiceOrderRepository orderRepository;
    private final AsServiceTrackRepository trackRepository;
    private final ContractRepository contractRepository;

    public FourSService(AsEquipmentLedgerRepository equipmentRepository,
                        AsMaintPlanRepository maintPlanRepository,
                        AsExperienceRepository experienceRepository,
                        AsServiceOrderRepository orderRepository,
                        AsServiceTrackRepository trackRepository,
                        ContractRepository contractRepository) {
        this.equipmentRepository = equipmentRepository;
        this.maintPlanRepository = maintPlanRepository;
        this.experienceRepository = experienceRepository;
        this.orderRepository = orderRepository;
        this.trackRepository = trackRepository;
        this.contractRepository = contractRepository;
    }

    // ==================== 4.6.7.1 4S设备台账与外供件维修履历 ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchEquipments(String keyword, String productType) {
        Specification<AsEquipmentLedger> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(productType) && !"ALL".equalsIgnoreCase(productType)) {
                ps.add(cb.equal(root.get("productType"), productType));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("equipmentNo")), lk),
                        cb.like(cb.lower(root.get("equipmentName")), lk),
                        cb.like(cb.lower(root.get("model")), lk),
                        cb.like(cb.lower(root.get("contractNo")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return equipmentRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "equipmentNo")).stream().map(e -> {
            List<AsServiceTrack> tracks = trackRepository.findByEquipmentNoOrderByTrackTimeDescIdDesc(e.getEquipmentNo());
            long externalFaults = tracks.stream().filter(t -> Boolean.TRUE.equals(t.getExternalPart())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("equipmentNo", e.getEquipmentNo());
            m.put("equipmentName", e.getEquipmentName());
            m.put("model", e.getModel());
            m.put("productType", e.getProductType());
            m.put("contractNo", e.getContractNo());
            m.put("customerName", e.getCustomerName());
            m.put("manufactureDate", e.getManufactureDate());
            m.put("factoryDate", e.getFactoryDate());
            m.put("warrantyExpireDate", e.getWarrantyExpireDate());
            m.put("inWarranty", e.getWarrantyExpireDate() != null && !e.getWarrantyExpireDate().isBefore(LocalDate.now()));
            m.put("runParamsJson", e.getRunParamsJson());
            m.put("partsConfigJson", e.getPartsConfigJson());
            m.put("remark", e.getRemark());
            m.put("repairCount", tracks.size());
            m.put("externalFaultCount", externalFaults);
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getEquipmentHistory(Long id) {
        AsEquipmentLedger e = equipmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "设备台账不存在"));
        List<AsServiceOrder> orders = orderRepository.findByEquipmentNoOrderByServiceTimeDescIdDesc(e.getEquipmentNo());
        List<AsServiceTrack> tracks = trackRepository.findByEquipmentNoOrderByTrackTimeDescIdDesc(e.getEquipmentNo());
        return Map.of("equipment", e, "orders", orders, "tracks", tracks);
    }

    @Transactional
    public AsEquipmentLedger saveEquipment(Long id, AfterSalesDtos.EquipmentSaveRequest req) {
        AsEquipmentLedger e;
        if (id != null) {
            e = equipmentRepository.findById(id).orElseThrow(() -> new BusinessException(404, "设备台账不存在"));
        } else {
            e = new AsEquipmentLedger();
            String no;
            if (StringUtils.hasText(req.equipmentNo())) {
                no = req.equipmentNo().trim();
                if (equipmentRepository.existsByEquipmentNo(no)) {
                    throw new BusinessException("设备出厂编号已存在：" + no);
                }
            } else {
                long seq = equipmentRepository.count() + 1;
                do {
                    no = "EQ-CQPB-2026-" + String.format("%03d", seq++);
                } while (equipmentRepository.existsByEquipmentNo(no));
            }
            e.setEquipmentNo(no);
        }
        e.setEquipmentName(req.equipmentName().trim());
        e.setModel(req.model().trim());
        e.setProductType(req.productType().trim());
        e.setContractNo(req.contractNo());
        if (StringUtils.hasText(req.contractNo())) {
            contractRepository.findByContractNo(req.contractNo().trim()).ifPresent(c -> {
                e.setContractId(c.getId());
                e.setCustomerId(c.getCustomerId());
            });
        }
        e.setCustomerName(req.customerName().trim());
        e.setManufactureDate(req.manufactureDate());
        e.setFactoryDate(req.factoryDate());
        e.setWarrantyExpireDate(req.warrantyExpireDate());
        e.setRunParamsJson(req.runParamsJson());
        e.setPartsConfigJson(req.partsConfigJson());
        e.setRemark(req.remark());
        return equipmentRepository.save(e);
    }

    // ==================== 4.6.7.2 售后维保计划（大类仅1套 + 定时到期提醒） ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchMaintPlans(String planScope, String productCategory) {
        Specification<AsMaintPlan> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(planScope) && !"ALL".equalsIgnoreCase(planScope)) {
                ps.add(cb.equal(root.get("planScope"), planScope));
            }
            if (StringUtils.hasText(productCategory) && !"ALL".equalsIgnoreCase(productCategory)) {
                ps.add(cb.equal(root.get("productCategory"), productCategory));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<AsMaintPlan> list = maintPlanRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "nextDueDate", "id"));
        List<AsMaintPlan> all = maintPlanRepository.findAll();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", all.size());
        stats.put("categoryPlanCount", all.stream().filter(p -> "CATEGORY".equals(p.getPlanScope())).count());
        stats.put("equipmentPlanCount", all.stream().filter(p -> "EQUIPMENT".equals(p.getPlanScope())).count());
        stats.put("overdueCount", all.stream().filter(p -> "OVERDUE".equals(p.getDueAlertStatus())).count());
        stats.put("dueSoonCount", all.stream().filter(p -> "DUE_SOON".equals(p.getDueAlertStatus())).count());
        return Map.of("records", list, "stats", stats);
    }

    @Transactional
    public AsMaintPlan saveMaintPlan(Long id, AfterSalesDtos.MaintPlanSaveRequest req) {
        String scope = req.planScope().trim().toUpperCase();
        String category = req.productCategory().trim();
        // 4.6.7.2 核心硬规则（M4-UT-03）：同一设备大类仅允许存在1套大类维保计划
        if ("CATEGORY".equals(scope)) {
            Optional<AsMaintPlan> existing = maintPlanRepository.findByPlanScopeAndProductCategory("CATEGORY", category);
            if (existing.isPresent() && (id == null || !existing.get().getId().equals(id))) {
                throw new BusinessException("设备大类【" + category + "】已存在标准维保计划，按4S规范同一大类仅允许建1套维护计划！");
            }
        }
        AsMaintPlan p = id != null
                ? maintPlanRepository.findById(id).orElseThrow(() -> new BusinessException(404, "维保计划不存在"))
                : new AsMaintPlan();
        p.setPlanScope(scope);
        p.setProductCategory(category);
        p.setEquipmentId("EQUIPMENT".equals(scope) ? req.equipmentId() : null);
        p.setEquipmentNo("EQUIPMENT".equals(scope) ? req.equipmentNo() : null);
        p.setEquipmentName("EQUIPMENT".equals(scope) ? req.equipmentName() : category + "通用维保标准");
        p.setMaintCycleDays(req.maintCycleDays());
        p.setMaintItems(req.maintItems().trim());
        p.setPrecautions(req.precautions());
        p.setPartsList(req.partsList());
        p.setNextDueDate(req.nextDueDate());
        p.setDueAlertStatus(computeDueStatus(req.nextDueDate()));
        p.setActive(true);
        return maintPlanRepository.save(p);
    }

    @Transactional
    public void deleteMaintPlan(Long id) {
        if (!maintPlanRepository.existsById(id)) throw new BusinessException(404, "维保计划不存在");
        maintPlanRepository.deleteById(id);
    }

    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public Map<String, Object> scanDueMaintPlans() {
        List<AsMaintPlan> activePlans = maintPlanRepository.findByActiveTrueOrderByNextDueDateAscIdAsc();
        List<AsMaintPlan> alerts = new ArrayList<>();
        for (AsMaintPlan p : activePlans) {
            String next = computeDueStatus(p.getNextDueDate());
            if (!next.equals(p.getDueAlertStatus())) {
                p.setDueAlertStatus(next);
                maintPlanRepository.save(p);
            }
            if (!"NORMAL".equals(next)) {
                alerts.add(p);
            }
        }
        return Map.of("scanned", activePlans.size(), "alertCount", alerts.size(), "alerts", alerts);
    }

    @Transactional(readOnly = true)
    public byte[] exportMaintPlansCsv() {
        List<AsMaintPlan> all = maintPlanRepository.findAll(Sort.by(Sort.Direction.ASC, "nextDueDate", "id"));
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("重庆水泵厂有限责任公司4S主动维保计划与备件提醒清单\n");
        sb.append("计划层级,设备大类,设备编号/名称,维保周期(天),下次维保日期,预警状态,维护项目,预设备件清单\n");
        for (AsMaintPlan p : all) {
            sb.append("CATEGORY".equals(p.getPlanScope()) ? "设备大类标准" : "单台具体设备").append(',')
                    .append(csv(p.getProductCategory())).append(',')
                    .append(csv((p.getEquipmentNo() != null ? p.getEquipmentNo() + " " : "") + p.getEquipmentName())).append(',')
                    .append(p.getMaintCycleDays()).append(',')
                    .append(p.getNextDueDate()).append(',')
                    .append(p.getDueAlertStatus()).append(',')
                    .append(csv(p.getMaintItems())).append(',')
                    .append(csv(p.getPartsList())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==================== 4.6.7.3 维修经验知识库 ====================

    @Transactional(readOnly = true)
    public List<AsExperience> searchExperiences(String deviceType, String keyword) {
        Specification<AsExperience> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(deviceType) && !"ALL".equalsIgnoreCase(deviceType)) {
                ps.add(cb.equal(root.get("deviceType"), deviceType));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("deviceType")), lk),
                        cb.like(cb.lower(root.get("caseType")), lk),
                        cb.like(cb.lower(root.get("faultSymptom")), lk),
                        cb.like(cb.lower(root.get("solutionDetail")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return experienceRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "caseDate", "id"));
    }

    @Transactional
    public AsExperience saveExperience(Long id, AfterSalesDtos.ExperienceSaveRequest req, String authorName) {
        AsExperience ex = id != null
                ? experienceRepository.findById(id).orElseThrow(() -> new BusinessException(404, "维修经验案例不存在"))
                : new AsExperience();
        ex.setDeviceType(req.deviceType().trim());
        ex.setCaseDate(req.caseDate() != null ? req.caseDate() : LocalDate.now());
        ex.setCaseType(req.caseType().trim());
        ex.setFaultSymptom(req.faultSymptom().trim());
        ex.setSolutionDetail(req.solutionDetail().trim());
        ex.setAttachmentName(req.attachmentName());
        ex.setAttachmentStoredName(req.attachmentStoredName());
        ex.setAuthorName(authorName);
        ex.setRemark(req.remark());
        return experienceRepository.save(ex);
    }

    @Transactional
    public void deleteExperience(Long id) {
        if (!experienceRepository.existsById(id)) throw new BusinessException(404, "维修经验案例不存在");
        experienceRepository.deleteById(id);
    }

    private String computeDueStatus(LocalDate dueDate) {
        LocalDate today = LocalDate.now();
        if (dueDate.isBefore(today)) return "OVERDUE";
        if (!dueDate.isAfter(today.plusDays(15))) return "DUE_SOON";
        return "NORMAL";
    }

    private String csv(String v) {
        if (v == null) return "";
        String c = v.replace("\r", " ").replace("\n", " ").replace("\"", "\"\"");
        return c.contains(",") ? "\"" + c + "\"" : c;
    }
}
