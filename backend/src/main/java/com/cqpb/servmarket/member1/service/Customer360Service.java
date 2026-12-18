package com.cqpb.servmarket.member1.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.entity.BaseCustomerContact;
import com.cqpb.servmarket.member1.repository.BaseCustomerContactRepository;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.SalesOpportunityStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class Customer360Service {

    private final BaseCustomerRepository customerRepository;
    private final BaseCustomerContactRepository contactRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;

    public Customer360Service(BaseCustomerRepository customerRepository,
                              BaseCustomerContactRepository contactRepository,
                              SalesOpportunityStubRepository oppRepository,
                              ContractRepository contractRepository,
                              ArPlanRepository arPlanRepository) {
        this.customerRepository = customerRepository;
        this.contactRepository = contactRepository;
        this.oppRepository = oppRepository;
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> searchCustomers(String keyword, String areaName, String industry, String creditLevel) {
        Specification<BaseCustomer> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("customerCode")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk),
                        cb.like(cb.lower(root.get("orderRep")), lk),
                        cb.like(cb.lower(root.get("industry")), lk)
                ));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                ps.add(cb.equal(root.get("areaName"), areaName));
            }
            if (StringUtils.hasText(industry) && !"ALL".equalsIgnoreCase(industry)) {
                ps.add(cb.equal(root.get("industry"), industry));
            }
            if (StringUtils.hasText(creditLevel) && !"ALL".equalsIgnoreCase(creditLevel)) {
                ps.add(cb.equal(root.get("creditLevel"), creditLevel));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<BaseCustomer> rows = customerRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "customerCode"));
        List<BaseCustomer> all = customerRepository.findAll();

        BigDecimal totalDebt = all.stream()
                .map(c -> c.getDebtAmount() == null ? BigDecimal.ZERO : c.getDebtAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long aaaCount = all.stream().filter(c -> "AAA".equalsIgnoreCase(c.getCreditLevel())).count();
        long contactCount = contactRepository.count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalCustomers", all.size());
        stats.put("aaaCount", aaaCount);
        stats.put("totalContacts", contactCount);
        stats.put("totalDebtAmount", totalDebt);

        return Map.of("records", rows, "stats", stats);
    }

    /**
     * 4.1.1.1 客户新增/修改：强制执行“客户名称唯一性校验（去空格标准化防重）”
     */
    @Transactional
    public BaseCustomer saveCustomer(Long id, BaseOaDtos.CustomerSaveRequest req) {
        String normalizedName = req.customerName().trim().replaceAll("\\s+", " ");
        Optional<BaseCustomer> dup = customerRepository.findByCustomerNameIgnoreCase(normalizedName);
        if (dup.isPresent() && (id == null || !dup.get().getId().equals(id))) {
            throw new BusinessException("客户单位名称已存在，违反唯一性校验规则：" + normalizedName);
        }

        BaseCustomer c;
        if (id != null) {
            c = customerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "客户档案不存在"));
        } else {
            c = new BaseCustomer();
            String code;
            if (StringUtils.hasText(req.customerCode())) {
                code = req.customerCode().trim();
                if (customerRepository.existsByCustomerCode(code)) {
                    throw new BusinessException("客户编号已存在：" + code);
                }
            } else {
                long seq = customerRepository.count() + 1;
                do {
                    code = "KH-2026-" + String.format("%03d", seq++);
                } while (customerRepository.existsByCustomerCode(code));
            }
            c.setCustomerCode(code);
            c.setDebtAmount(BigDecimal.ZERO);
        }

        c.setCustomerName(normalizedName);
        c.setAreaName(StringUtils.hasText(req.areaName()) ? req.areaName().trim() : "西南片区");
        c.setIndustry(StringUtils.hasText(req.industry()) ? req.industry().trim() : "工业制造");
        c.setBuyerType(StringUtils.hasText(req.buyerType()) ? req.buyerType().trim() : "终端客户");
        c.setOrderRep(req.orderRep());
        c.setAddress(req.address());
        c.setRegion(StringUtils.hasText(req.region()) ? req.region().trim() : c.getAreaName());
        c.setPhone(req.phone());
        c.setCreditLevel(StringUtils.hasText(req.creditLevel()) ? req.creditLevel().trim() : "A");
        c.setInvoicePhone(req.invoicePhone());
        c.setInvoiceAddr(req.invoiceAddr());
        c.setBankName(req.bankName());
        c.setBankAccount(req.bankAccount());
        c.setTaxNo(req.taxNo());
        c.setFax(req.fax());
        c.setZipCode(req.zipCode());
        c.setRemark(req.remark());
        return customerRepository.save(c);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        BaseCustomer c = customerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "客户档案不存在"));
        if (!contractRepository.findByCustomerId(id).isEmpty()) {
            throw new BusinessException("该客户已关联销售合同，不可删除档案");
        }
        contactRepository.deleteByCustomerId(id);
        customerRepository.delete(c);
    }

    @Transactional
    public BaseCustomer updateCustomerDebt(Long id, BigDecimal debtAmount) {
        BaseCustomer c = customerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "客户档案不存在"));
        c.setDebtAmount(debtAmount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        return customerRepository.save(c);
    }

    /**
     * 4.1.1.2 客户360°详情聚合视图（5大关联页签：关键人物 / 项目机会 / 合同与回款 / 应收欠款明细 / 服务与来访摘要）
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getCustomerAggregate(Long id) {
        BaseCustomer c = customerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "客户档案不存在"));

        List<BaseCustomerContact> contacts = contactRepository.findByCustomerIdOrderByPrimaryContactDescIdAsc(id);

        List<Map<String, Object>> opportunities = oppRepository.findAll().stream()
                .filter(o -> Objects.equals(o.getCustomerId(), id) || c.getCustomerName().equals(o.getCustomerName()))
                .map(o -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", o.getId());
                    m.put("oppNo", o.getOppNo());
                    m.put("oppName", o.getOppName());
                    m.put("projectName", o.getProjectName());
                    m.put("areaName", o.getAreaName());
                    m.put("budgetAmount", o.getBudgetAmount());
                    m.put("status", o.getStatus());
                    return m;
                }).toList();

        List<Contract> contractEntities = contractRepository.findByCustomerId(id);
        List<Map<String, Object>> contracts = new ArrayList<>();
        List<Map<String, Object>> arPlans = new ArrayList<>();
        BigDecimal totalContractAmt = BigDecimal.ZERO;
        BigDecimal totalPaidAmt = BigDecimal.ZERO;

        for (Contract con : contractEntities) {
            totalContractAmt = totalContractAmt.add(con.getTotalAmount());
            totalPaidAmt = totalPaidAmt.add(con.getPaidAmount());
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", con.getId());
            cm.put("contractNo", con.getContractNo());
            cm.put("contractName", con.getProjectName());
            cm.put("deptName", con.getHandlerDept());
            cm.put("totalAmount", con.getTotalAmount());
            cm.put("paidAmount", con.getPaidAmount());
            cm.put("approvalStatus", con.getApprovalStatus());
            cm.put("signDate", con.getSignDate());
            cm.put("deliveryDate", con.getDeliveryDate());
            cm.put("overallProgress", con.getExecProgress() != null ? con.getExecProgress().getOverallPercent() : 0);
            contracts.add(cm);

            for (ArPlan p : arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(con.getId())) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("id", p.getId());
                pm.put("arNo", p.getArNo());
                pm.put("contractNo", p.getContractNo());
                pm.put("stageName", p.getStageName());
                pm.put("planAmount", p.getDueAmount());
                pm.put("receivedAmount", p.getPaidAmount());
                pm.put("dueDate", p.getDueDate());
                pm.put("arStatus", p.getArStatus());
                pm.put("overdueDays", p.getOverdueDays());
                arPlans.add(pm);
            }
        }

        // 契约聚合：来访与售后概览（在成员2/成员4联调分支合入后可无缝替换实时数据）
        List<Map<String, Object>> visitTimeline = List.of(
                Map.of("date", "2026-11-25", "matter", "厂内高压泵水压试验现场见证与技术交流", "liaison", "李明远 · 销售处", "status", "已接待"),
                Map.of("date", "2026-10-12", "matter", "年度泵类备品备件框架协议续签回访", "liaison", "刘晓梅 · 销售处", "status", "已转商机")
        );
        List<Map<String, Object>> afterSalesFeed = contracts.stream().map(con -> {
            Map<String, Object> af = new LinkedHashMap<>();
            af.put("contractNo", con.get("contractNo"));
            af.put("contractName", con.get("contractName"));
            af.put("serviceScope", "4S全生命周期维保档案已就绪（成员4联调契约）");
            af.put("status", "质保跟踪正常");
            return af;
        }).toList();

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("contactCount", contacts.size());
        kpi.put("oppCount", opportunities.size());
        kpi.put("contractCount", contracts.size());
        kpi.put("totalContractAmount", totalContractAmt);
        kpi.put("totalPaidAmount", totalPaidAmt);
        kpi.put("overdueArCount", arPlans.stream().filter(a -> "OVERDUE".equals(a.get("arStatus"))).count());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("customer", c);
        res.put("kpi", kpi);
        res.put("contacts", contacts);
        res.put("opportunities", opportunities);
        res.put("contracts", contracts);
        res.put("arPlans", arPlans);
        res.put("visits", visitTimeline);
        res.put("afterSales", afterSalesFeed);
        return res;
    }

    // ---- 4.1.1.2 客户关键人物 CRUD ----

    @Transactional
    public BaseCustomerContact saveContact(Long customerId, Long contactId, BaseOaDtos.ContactSaveRequest req) {
        if (!customerRepository.existsById(customerId)) {
            throw new BusinessException(404, "所属客户档案不存在");
        }
        BaseCustomerContact ct;
        if (contactId != null) {
            ct = contactRepository.findById(contactId).orElseThrow(() -> new BusinessException(404, "关键人物不存在"));
            if (!Objects.equals(ct.getCustomerId(), customerId)) {
                throw new BusinessException(400, "关键人物与客户不匹配");
            }
        } else {
            ct = new BaseCustomerContact();
            ct.setCustomerId(customerId);
            long cnt = contactRepository.findByCustomerIdOrderByPrimaryContactDescIdAsc(customerId).size() + 1;
            ct.setContactCode(StringUtils.hasText(req.contactCode()) ? req.contactCode().trim() : "KP-" + customerId + "-" + String.format("%02d", cnt));
        }
        ct.setName(req.name().trim());
        ct.setGender(StringUtils.hasText(req.gender()) ? req.gender() : "男");
        ct.setBirthday(req.birthday());
        ct.setTitle(req.title());
        ct.setPhone(req.phone());
        ct.setDirectLeader(req.directLeader());
        ct.setDutyRole(StringUtils.hasText(req.dutyRole()) ? req.dutyRole() : "部门主管");
        ct.setPrimaryContact(Boolean.TRUE.equals(req.primaryContact()));
        ct.setRemark(req.remark());
        return contactRepository.save(ct);
    }

    @Transactional
    public void deleteContact(Long contactId) {
        if (!contactRepository.existsById(contactId)) throw new BusinessException(404, "关键人物不存在");
        contactRepository.deleteById(contactId);
    }
}
