package com.cqpb.servmarket.member1.config;

import com.cqpb.servmarket.member1.entity.*;
import com.cqpb.servmarket.member1.repository.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class Member1DataInitializer {

    private final BaseCustomerRepository customerRepository;
    private final BaseCustomerContactRepository contactRepository;
    private final BaseSalesAreaRepository areaRepository;
    private final BaseMarketerRepository marketerRepository;
    private final BaseTransferLogRepository transferLogRepository;
    private final BaseProductRepository productRepository;
    private final SysDictItemRepository dictRepository;
    private final OaCompanyInfoRepository infoRepository;
    private final OaItineraryRepository itineraryRepository;
    private final OaWeeklyReportRepository reportRepository;

    public Member1DataInitializer(BaseCustomerRepository customerRepository,
                                  BaseCustomerContactRepository contactRepository,
                                  BaseSalesAreaRepository areaRepository,
                                  BaseMarketerRepository marketerRepository,
                                  BaseTransferLogRepository transferLogRepository,
                                  BaseProductRepository productRepository,
                                  SysDictItemRepository dictRepository,
                                  OaCompanyInfoRepository infoRepository,
                                  OaItineraryRepository itineraryRepository,
                                  OaWeeklyReportRepository reportRepository) {
        this.customerRepository = customerRepository;
        this.contactRepository = contactRepository;
        this.areaRepository = areaRepository;
        this.marketerRepository = marketerRepository;
        this.transferLogRepository = transferLogRepository;
        this.productRepository = productRepository;
        this.dictRepository = dictRepository;
        this.infoRepository = infoRepository;
        this.itineraryRepository = itineraryRepository;
        this.reportRepository = reportRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedMember1Data() {
        if (areaRepository.count() > 0) {
            return;
        }
        enrichCustomersAndSeedContacts();
        seedAreasMarketersAndLogs();
        seedProductsAndDicts();
        seedOaData();
    }

    private void enrichCustomersAndSeedContacts() {
        List<BaseCustomer> customers = customerRepository.findAll();
        for (BaseCustomer c : customers) {
            switch (c.getCustomerCode()) {
                case "KH-2026-001" -> {
                    fillTax(c, "重庆长寿区", "023-68971199", "重庆市长寿区晏家化工园1号", "中国工商银行重庆长寿支行", "3100028509200188231", "91500115MA5U8K120A", "023-68971100", "401254", "中石化西南重点战略合作伙伴");
                    addContact(c.getId(), "KP-01", "周建国", "男", "1976-04-12", "机动设备处处长", "13983112201", "王副总", "决策者", true, "负责高压锅炉给水泵技改总审批");
                    addContact(c.getId(), "KP-02", "陈晓琳", "女", "1985-09-20", "采购科主管", "13983112288", "周建国", "部门主管", false, "对接商务报价与回款进度");
                }
                case "KH-2026-002" -> {
                    fillTax(c, "上海徐汇区", "021-54098800", "上海市徐汇区田林路188号", "中国建设银行上海徐汇支行", "31001512200050031982", "91310104789210345X", "021-54098810", "200233", "国家电投华东核电核心成套总包客户");
                    addContact(c.getId(), "KP-03", "林致远", "男", "1978-07-08", "核电成套项目总监", "13817229011", "分管副总", "决策者", true, "主抓3号机组核二级辅泵招标");
                    addContact(c.getId(), "KP-04", "沈工", "男", "1988-02-16", "核电主泵技术工程师", "13817229055", "林致远", "普通员工", false, "对接API/核级试验大纲澄清");
                }
                case "KH-2026-003" -> {
                    fillTax(c, "河北唐山", "0315-8821000", "河北省唐山市曹妃甸工业区", "中国银行唐山曹妃甸支行", "100147910288", "91130200665288123R", "0315-8821040", "063200", "冶金高压除鳞泵核心终端用户");
                    addContact(c.getId(), "KP-05", "赵德明", "男", "1974-11-03", "能源动力厂副厂长", "13703258812", "厂长", "决策者", true, "关注交货周期与呆滞替代降本");
                }
                case "KH-2026-004" -> {
                    fillTax(c, "广东湛江", "0759-3902200", "广东省湛江市坡头区南油大道", "中国农业银行湛江坡头支行", "44618001040019283", "91440800712299012M", "0759-3902210", "524057", "海上油气注水泵撬标杆客户");
                    addContact(c.getId(), "KP-06", "陈海峰", "男", "1981-05-19", "海洋工程采办经理", "13922098810", "采办总监", "部门主管", true, "负责防爆撬装验收与外贸商检");
                }
                case "KH-2026-005" -> {
                    fillTax(c, "四川德阳", "0838-2561000", "四川省德阳市旌阳区工业大道", "招商银行德阳分行", "838900129310801", "91510600MA6210982P", "0838-2561090", "618000", "西南建材余热发电长期合作用户");
                    addContact(c.getId(), "KP-07", "吴庆华", "男", "1979-12-01", "设备维护部部长", "13881029912", "生产副总", "部门主管", true, "负责余热发电给水泵大修与备件采购");
                }
            }
            customerRepository.save(c);
        }
    }

    private void fillTax(BaseCustomer c, String region, String invPhone, String invAddr, String bank,
                         String acc, String taxNo, String fax, String zip, String remark) {
        c.setRegion(region);
        c.setInvoicePhone(invPhone);
        c.setInvoiceAddr(invAddr);
        c.setBankName(bank);
        c.setBankAccount(acc);
        c.setTaxNo(taxNo);
        c.setFax(fax);
        c.setZipCode(zip);
        c.setRemark(remark);
    }

    private void addContact(Long cid, String code, String name, String gender, String birth,
                            String title, String phone, String leader, String role, boolean primary, String remark) {
        BaseCustomerContact ct = new BaseCustomerContact();
        ct.setCustomerId(cid);
        ct.setContactCode(code);
        ct.setName(name);
        ct.setGender(gender);
        ct.setBirthday(LocalDate.parse(birth));
        ct.setTitle(title);
        ct.setPhone(phone);
        ct.setDirectLeader(leader);
        ct.setDutyRole(role);
        ct.setPrimaryContact(primary);
        ct.setRemark(remark);
        contactRepository.save(ct);
    }

    private void seedAreasMarketersAndLogs() {
        BaseSalesArea a1 = addArea("PQ-001", "西南片区", "销售处", "李明远", "覆盖重庆、四川、云南、贵州石化与电力客户");
        BaseSalesArea a2 = addArea("PQ-002", "华东片区", "销售处", "周志强", "覆盖上海、江苏、浙江核电及石化总包客户");
        BaseSalesArea a3 = addArea("PQ-003", "华北片区", "成套处", "王建军", "覆盖京津冀、山西、内蒙钢铁冶金与煤化工客户");
        BaseSalesArea a4 = addArea("PQ-004", "华南片区", "外贸处", "陈海峰", "覆盖广东、广西、海南海洋油气与出口项目");
        BaseSalesArea a5 = addArea("PQ-005", "西北片区", "成套处", "张国华", "覆盖陕西、新疆能源化工与输水泵站重点项目");

        BaseMarketer m1 = addMarketer("YX-001", "area_mgr", "李明远", "男", "1982-06-15", "13883010001", a1, "片区负责人");
        addMarketer("YX-002", "sales_clerk", "刘晓梅", "女", "1990-03-22", "13883010002", a1, "销售内勤");
        addMarketer("YX-003", null, "杨凯文", "男", "1992-08-11", "13883010003", a1, "高级销售代表");
        addMarketer("YX-004", "area_mgr2", "周志强", "男", "1980-10-05", "13916220004", a2, "片区负责人");
        BaseMarketer m5 = addMarketer("YX-005", null, "孙雅琪", "女", "1993-05-19", "13916220005", a2, "大客户经理");
        addMarketer("YX-006", "dept_mgr", "王建军", "男", "1977-01-28", "13701120006", a3, "成套处负责人");
        addMarketer("YX-007", null, "韩志远", "男", "1989-11-09", "13701120007", a3, "冶金行业销售代表");
        addMarketer("YX-008", null, "林海洋", "男", "1987-04-17", "13922010008", a4, "外贸项目经理");
        addMarketer("YX-009", null, "马振宇", "男", "1991-07-02", "13892010009", a5, "驻外销售工程师");

        BaseTransferLog t1 = new BaseTransferLog();
        t1.setMarketerId(m5.getId());
        t1.setEmpCode(m5.getEmpCode());
        t1.setMarketerName(m5.getName());
        t1.setFromAreaName("西南片区");
        t1.setToAreaName("华东片区");
        t1.setTransferTime(LocalDateTime.now().minusDays(18));
        t1.setOperatorName("王建军");
        t1.setReason("支援长三角芳烃项目与华东核电标段跟进");
        transferLogRepository.save(t1);

        BaseTransferLog t2 = new BaseTransferLog();
        t2.setMarketerId(m1.getId());
        t2.setEmpCode(m1.getEmpCode());
        t2.setMarketerName(m1.getName());
        t2.setFromAreaName("西北片区");
        t2.setToAreaName("西南片区");
        t2.setTransferTime(LocalDateTime.now().minusDays(45));
        t2.setOperatorName("张国华");
        t2.setReason("主持西南总部川维二期重点客户团队");
        transferLogRepository.save(t2);
    }

    private BaseSalesArea addArea(String code, String name, String dept, String leader, String remark) {
        BaseSalesArea a = new BaseSalesArea();
        a.setAreaCode(code);
        a.setAreaName(name);
        a.setParentDept(dept);
        a.setLeaderName(leader);
        a.setRemark(remark);
        return areaRepository.save(a);
    }

    private BaseMarketer addMarketer(String code, String username, String name, String gender,
                                     String birth, String phone, BaseSalesArea area, String pos) {
        BaseMarketer m = new BaseMarketer();
        m.setEmpCode(code);
        m.setUsername(username);
        m.setName(name);
        m.setGender(gender);
        m.setBirthday(LocalDate.parse(birth));
        m.setPhone(phone);
        m.setAreaId(area.getId());
        m.setAreaName(area.getAreaName());
        m.setPosition(pos);
        return marketerRepository.save(m);
    }

    private void seedProductsAndDicts() {
        addProduct("DT-001", "单体设备", "高压锅炉给水多级离心泵", "DG155-67x9", "流量155m³/h · 扬程603m · 功率400kW · 材质2Cr13", "2450×920×1150mm", "680000.00", "2850kg", "45天", "[{\"originalName\":\"DG155-67x9技术样本手册.pdf\",\"storedName\":\"\"}]", "重泵明星主推锅炉给水泵型号");
        addProduct("DT-002", "单体设备", "冶金高压除鳞离心泵", "D280-95x6", "流量280m³/h · 出口压力18MPa · 双相钢2205", "2860×1040×1280mm", "960000.00", "3600kg", "60天", "[{\"originalName\":\"D280除鳞泵性能曲线图.pdf\",\"storedName\":\"\"}]", "专供热轧产线除鳞系统");
        addProduct("DT-003", "单体设备", "API610化工流程泵", "ZA125-315", "流量180m³/h · 扬程125m · 316L耐腐蚀", "1420×680×860mm", "290000.00", "760kg", "25天", "[]", "符合API610第12版标准");

        addProduct("PJ-001", "备品备件", "多级泵耐高温转子总成", "ZD250-100", "动平衡精度G2.5 · 含叶轮/平衡盘/泵轴", "1680×360×360mm", "245000.00", "420kg", "15天", "[]", "适配DG系列高压给水泵大修");
        addProduct("PJ-002", "备品备件", "双端面集装式机械密封", "MF-140A", "碳化硅动静环 · 氟橡胶辅助密封 · 耐压4.0MPa", "260×260×180mm", "112000.00", "38kg", "7天", "[]", "易损关键密封组件，常备现货");
        addProduct("PJ-003", "备品备件", "高压柱塞阀箱体总成", "3ZB-FX2205", "锻造双相钢2205 · 水压试验45MPa", "920×540×480mm", "168000.00", "610kg", "20天", "[]", "适配海上注水往复泵");

        addProduct("CT-001", "设备成套", "核二级电动辅助给水泵组", "HD-300/140", "核质保HAF601 · 含防爆变频柜/公共底座/膜片联轴器", "3600×1450×1650mm", "1100000.00", "5400kg", "90天", "[{\"originalName\":\"核二级辅泵成套技术协议模板.pdf\",\"storedName\":\"\"}]", "核电成套标杆产品");
        addProduct("CT-002", "设备成套", "海上平台三柱塞注水泵撬", "3ZB-160/32", "压力32MPa · 防爆撬装集成 · 含仪表控制系统", "4200×2100×2200mm", "1180000.00", "7800kg", "75天", "[]", "含DNV船级社认证选项");
        addProduct("CT-003", "设备成套", "余热发电节能给水泵组", "DG85-80x8", "效率≥82% · 含永磁变频调速柜与在线监测包", "2700×1100×1320mm", "400000.00", "2100kg", "35天", "[]", "建材水泥余热发电首选");

        addDict("INDUSTRY", "石油化工", "PETROCHEM", 1, "石化与炼化装置");
        addDict("INDUSTRY", "电力核电", "NUCLEAR_POWER", 2, "火电与核电岛");
        addDict("INDUSTRY", "冶金钢铁", "METALLURGY", 3, "热轧除鳞与高炉循环");
        addDict("INDUSTRY", "海洋油气", "OFFSHORE", 4, "海上平台注水与采油");
        addDict("INDUSTRY", "建材环保", "CEMENT_ENV", 5, "余热发电与脱硫脱硝");
        addDict("BUYER_TYPE", "国企终端", "SOE_END", 1, "大型央国企最终用户");
        addDict("BUYER_TYPE", "成套总包", "EPC", 2, "EPC工程总包方");
        addDict("BUYER_TYPE", "外贸合作", "OVERSEAS", 3, "出口贸易商与海外业主");
        addDict("DEPT_TYPE", "销售处", "SALES", 1, "国内标准与大客户销售");
        addDict("DEPT_TYPE", "成套处", "COMPLETE", 2, "核电/大型撬装成套总包");
        addDict("DEPT_TYPE", "外贸处", "FOREIGN", 3, "国际市场与API出口项目");
        addDict("CREDIT_LEVEL", "AAA 战略优信", "AAA", 1, "最高信用额度与优先排产");
        addDict("CREDIT_LEVEL", "AA 优质客户", "AA", 2, "良好信用等级");
        addDict("CREDIT_LEVEL", "A 标准客户", "A", 3, "常规信用等级");
    }

    private void addProduct(String code, String type, String name, String model, String params,
                            String dims, String price, String weight, String cycle, String attach, String remark) {
        BaseProduct p = new BaseProduct();
        p.setProductCode(code);
        p.setProductType(type);
        p.setProductName(name);
        p.setModel(model);
        p.setSpecParams(params);
        p.setDimensions(dims);
        p.setRefPrice(new BigDecimal(price));
        p.setWeight(weight);
        p.setDeliveryCycle(cycle);
        p.setAttachmentsJson(attach);
        p.setRemark(remark);
        productRepository.save(p);
    }

    private void addDict(String type, String label, String val, int order, String remark) {
        SysDictItem d = new SysDictItem();
        d.setDictType(type);
        d.setDictLabel(label);
        d.setDictValue(val);
        d.setSortOrder(order);
        d.setRemark(remark);
        dictRepository.save(d);
    }

    private void seedOaData() {
        addInfo("关于2026年第四季度呆滞库存降库激励与提成加倍政策通知", "公司政策",
                "为加速消化全厂高库龄呆滞泵组及关键转子备件，自2026年11月1日起，营销人员通过“4.2.5销售降库管理”成功锁定并由成员3签单消耗呆滞库存的，单笔业绩提成系数上浮1.5倍；同时各片区负责人在报价阶段须优先检索呆滞替代库。",
                "张国华", LocalDateTime.now().minusDays(12), "PUBLISHED", "[{\"originalName\":\"2026Q4降库激励实施细则.pdf\",\"storedName\":\"\"}]", 68);
        addInfo("新一代API610第12版ZA系列化工流程泵技术亮点与选型手册", "新产品资料",
                "研发中心已完成ZA125-315/ZA150-400系列高温耐蚀流程泵水力模型升级，效率提升3.8%，汽蚀余量NPSHr降低0.6m，现发布最新版性能曲线、外形安装图及销售处/外贸处推荐指导价区间。",
                "刘晓梅", LocalDateTime.now().minusDays(6), "PUBLISHED", "[{\"originalName\":\"API610-ZA系列新品技术白皮书.pdf\",\"storedName\":\"\"}]", 45);
        addInfo("核二级电动辅助给水泵成套项目招投标商务条款避坑培训课件", "培训资料",
                "结合华东核电3号机组辅泵中标实战案例，系统梳理核电项目付款节点设置（50%-40%-10%）、质保期外备件承诺、四级会签合同审核要点及应收账款FIFO核销规范，供各片区营销新员工学习。",
                "王建军", LocalDateTime.now().minusDays(3), "PUBLISHED", "[{\"originalName\":\"核电项目招投标与合同风控培训.pptx\",\"storedName\":\"\"}]", 39);
        addInfo("2027年春季营销峰会筹备草案（内部征求意见稿）", "公司政策",
                "拟定于2027年3月上旬在重庆总部召开重点石化与核电大客户峰会，请各片区负责人本月底前报送拟邀关键决策人名单。",
                "刘晓梅", null, "DRAFT", "[]", 5);

        addItinerary("area_mgr", "李明远", "西南片区", "川维化工二期高压给水泵现场回访与欠款催收", "重庆长寿晏家工业园", LocalDate.now().minusDays(1), "已对接周建国处长，确认54万元逾期发货款将于本周五走财务电汇流程", "SUBMITTED");
        addItinerary("area_mgr2", "周志强", "华东片区", "长三角芳烃流程泵招标技术澄清与联合报价", "上海徐汇区设计院", LocalDate.now(), "完成耐腐蚀316L选型确认，同步推荐2台呆滞替代离心泵缩短交期", "SUBMITTED");
        addItinerary("dept_mgr", "王建军", "华北片区", "京唐钢厂除鳞泵组现场勘测及核电合同推进", "河北唐山曹妃甸", LocalDate.now().plusDays(1), "拟核查现场基础尺寸并推动合同四级会签", "SUBMITTED");
        addItinerary("sales_clerk", "刘晓梅", "西南片区", "德阳西南水泥余热发电备件交付回访", "四川德阳旌阳区", LocalDate.now().plusDays(2), "计划核对装箱单与发票开具信息", "DRAFT");

        addReport("sales_clerk", "刘晓梅", "西南片区", LocalDate.now().minusDays(3), "2026年第50周工作周报（销售内勤）",
                "1. 完成川维化工与西南水泥两份客户开票税务资料核对；2. 录入昆阳磷化工等2条新商机并协助制作长三角项目171万元含税报价单；3. 跟进逾期应收提醒2笔。",
                "1. 推动鄂尔多斯临时客户商机核名提交；2. 整理四季度价格本外贸处调价清单；3. 配合片区负责人完成川维54万发货款入账核销。",
                "需成套处补充核二级辅泵最新交期参数", "SUBMITTED", "报价单与应收跟进非常扎实，下周重点紧盯川维回款到账！", "李明远");
        addReport("area_mgr", "李明远", "西南片区", LocalDate.now().minusDays(2), "2026年第50周西南片区营销周报",
                "1. 带队回访川维化工并推动二期改造合同生产进度至70%；2. 联动华东片区共享OPP-2026-016商机；3. 推动西南水泥120万已中标项目启动合同起草。",
                "1. 落实川维54万逾期款项回收；2. 拜访云南磷化工客户争取二期框架协议。",
                "建议公司批准西南片区增配1名驻外技术支持", "SUBMITTED", "跨片区协同模式值得全厂推广，驻外技术支持人选周一办公会敲定。", "张国华");
        addReport("area_mgr2", "周志强", "华东片区", LocalDate.now().minusDays(2), "2026年第50周华东片区营销周报",
                "1. 华东核电3号机组330万合同已推进至第3级公司领导审批；2. 长三角芳烃流程泵标书已提交待领导终审，搭配2套呆滞泵降本显著。",
                "1. 拿到核电项目四级终审并下达铸件采购；2. 跟进长三角公开招标开标结果。",
                "", "SUBMITTED", null, null);
        addReport("sales_clerk", "刘晓梅", "西南片区", LocalDate.now(), "2026年第51周工作周报（草稿）",
                "1. 整理本周新产品技术白皮书发布至4.7公司信息栏；2. 完成3笔新报价单价格核对。",
                "1. 继续跟踪年底应收清欠；2. 准备年终客户360°信用复评台账。",
                "待补充周五回款数据后提交", "DRAFT", null, null);
    }

    private void addInfo(String title, String type, String content, String pub,
                         LocalDateTime time, String status, String attach, int views) {
        OaCompanyInfo info = new OaCompanyInfo();
        info.setTitle(title);
        info.setInfoType(type);
        info.setContent(content);
        info.setPublisherName(pub);
        info.setPublishTime(time);
        info.setStatus(status);
        info.setAttachmentsJson(attach);
        info.setViewCount(views);
        infoRepository.save(info);
    }

    private void addItinerary(String u, String rn, String area, String act, String loc,
                              LocalDate date, String actual, String status) {
        OaItinerary it = new OaItinerary();
        it.setUsername(u);
        it.setRealName(rn);
        it.setAreaName(area);
        it.setActivityName(act);
        it.setLocation(loc);
        it.setPlanTime(date);
        it.setActualDesc(actual);
        it.setStatus(status);
        itineraryRepository.save(it);
    }

    private void addReport(String u, String rn, String area, LocalDate date, String title,
                           String summary, String plan, String remark, String status,
                           String comment, String reviewer) {
        OaWeeklyReport r = new OaWeeklyReport();
        r.setUsername(u);
        r.setRealName(rn);
        r.setAreaName(area);
        r.setReportDate(date);
        r.setReportTitle(title);
        r.setThisWeekSummary(summary);
        r.setNextWeekPlan(plan);
        r.setRemark(remark);
        r.setStatus(status);
        if (comment != null) {
            r.setLeaderComment(comment);
            r.setReviewedBy(reviewer);
            r.setReviewedAt(LocalDateTime.now().minusDays(1));
        }
        reportRepository.save(r);
    }
}
