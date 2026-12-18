package com.cqpb.servmarket.member4.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class IotMonitorService {

    private final IotSpaceNodeRepository spaceNodeRepository;
    private final IotMeterPointRepository meterPointRepository;
    private final IotAnalysisModelRepository analysisModelRepository;
    private final IotTelemetryRepository telemetryRepository;
    private final IotAlarmLogRepository alarmLogRepository;
    private final AsExperienceRepository experienceRepository;

    public IotMonitorService(IotSpaceNodeRepository spaceNodeRepository,
                             IotMeterPointRepository meterPointRepository,
                             IotAnalysisModelRepository analysisModelRepository,
                             IotTelemetryRepository telemetryRepository,
                             IotAlarmLogRepository alarmLogRepository,
                             AsExperienceRepository experienceRepository) {
        this.spaceNodeRepository = spaceNodeRepository;
        this.meterPointRepository = meterPointRepository;
        this.analysisModelRepository = analysisModelRepository;
        this.telemetryRepository = telemetryRepository;
        this.alarmLogRepository = alarmLogRepository;
        this.experienceRepository = experienceRepository;
    }

    // ==================== 4.6.8.1 空间树 / 表计点位 / 虚拟公式建模 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getRealtimeOverview(String equipmentNo) {
        List<IotSpaceNode> nodes = spaceNodeRepository.findAllByOrderBySortOrderAscIdAsc();
        List<IotMeterPoint> allPoints = meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();
        List<IotMeterPoint> filteredPoints = StringUtils.hasText(equipmentNo) && !"ALL".equalsIgnoreCase(equipmentNo)
                ? allPoints.stream().filter(p -> equipmentNo.equals(p.getEquipmentNo())).toList()
                : allPoints;
        List<IotAnalysisModel> models = analysisModelRepository.findAllByOrderByClassifyTypeAscIdAsc();
        List<IotAlarmLog> alarms = alarmLogRepository.findAllByOrderByAlarmTimeDescIdDesc();
        long unacked = alarmLogRepository.countByAckStatus("UNACKED");

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("spaceNodes", nodes);
        res.put("points", filteredPoints);
        res.put("allPoints", allPoints);
        res.put("analysisModels", models);
        res.put("alarms", alarms.stream().limit(20).toList());
        res.put("unackedAlarmCount", unacked);
        res.put("serverTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return res;
    }

    @Transactional
    public IotSpaceNode createSpaceNode(AfterSalesDtos.SpaceNodeCreateRequest req) {
        IotSpaceNode n = new IotSpaceNode();
        n.setParentId(req.parentId());
        n.setNodeType(req.nodeType().trim().toUpperCase());
        n.setNodeName(req.nodeName().trim());
        String code;
        if (StringUtils.hasText(req.nodeCode())) {
            code = req.nodeCode().trim();
            if (spaceNodeRepository.existsByNodeCode(code)) {
                throw new BusinessException("空间节点编码已存在：" + code);
            }
        } else {
            long seq = spaceNodeRepository.count() + 1;
            do {
                code = "SP-" + String.format("%03d", seq++);
            } while (spaceNodeRepository.existsByNodeCode(code));
        }
        n.setNodeCode(code);
        n.setEquipmentNo(req.equipmentNo());
        n.setSortOrder((int) spaceNodeRepository.count() + 1);
        return spaceNodeRepository.save(n);
    }

    @Transactional
    public IotMeterPoint createMeterPoint(AfterSalesDtos.MeterPointSaveRequest req) {
        IotMeterPoint mp = new IotMeterPoint();
        mp.setSpaceNodeId(req.spaceNodeId());
        mp.setEquipmentNo(req.equipmentNo().trim());
        String mCode = StringUtils.hasText(req.meterCode()) ? req.meterCode().trim() : "MT-" + (meterPointRepository.count() + 101);
        String pCode = StringUtils.hasText(req.pointCode()) ? req.pointCode().trim().toUpperCase() : "PT_" + (meterPointRepository.count() + 101);
        if (meterPointRepository.existsByMeterCode(mCode) || meterPointRepository.existsByPointCode(pCode)) {
            throw new BusinessException("表计编码或点位编码已存在");
        }
        mp.setMeterCode(mCode);
        mp.setMeterName(req.meterName().trim());
        mp.setMeterType(req.meterType().trim());
        mp.setPointCode(pCode);
        mp.setPointType(req.pointType().trim().toUpperCase());
        mp.setUnit(req.unit());
        mp.setRatio(req.ratio() != null ? req.ratio() : BigDecimal.ONE);
        mp.setCollectMode(StringUtils.hasText(req.collectMode()) ? req.collectMode().trim().toUpperCase() : "AUTO");
        mp.setAlarmMin(req.alarmMin());
        mp.setAlarmMax(req.alarmMax());
        mp.setFormulaExpr(req.formulaExpr());
        mp.setStaticAttrsJson(req.staticAttrsJson());
        mp.setLatestTime(LocalDateTime.now());
        mp = meterPointRepository.save(mp);

        if ("VIRTUAL".equals(mp.getPointType()) && StringUtils.hasText(mp.getFormulaExpr())) {
            recomputeVirtualPoints(LocalDateTime.now(), "AUTO");
            mp = meterPointRepository.findById(mp.getId()).orElse(mp);
        }
        return mp;
    }

    /**
     * 4.6.8.1 修改虚拟表计计算公式后实时生效并重算
     */
    @Transactional
    public IotMeterPoint updateVirtualFormula(Long id, AfterSalesDtos.FormulaUpdateRequest req) {
        IotMeterPoint mp = meterPointRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "表计点位不存在"));
        mp.setFormulaExpr(req.formulaExpr().trim());
        if (req.alarmMin() != null) mp.setAlarmMin(req.alarmMin());
        if (req.alarmMax() != null) mp.setAlarmMax(req.alarmMax());
        // 试算校验公式语法合法性
        Map<String, Double> env = buildLatestEnv();
        double evaluated = evalExpression(mp.getFormulaExpr(), env);
        BigDecimal val = BigDecimal.valueOf(evaluated).setScale(3, RoundingMode.HALF_UP);
        mp.setLatestValue(val);
        mp.setLatestTime(LocalDateTime.now());
        checkAndRecordAlarm(mp, val, mp.getLatestTime());
        meterPointRepository.save(mp);
        saveTelemetryPoint(mp.getPointCode(), val, val, LocalDateTime.now(), "AUTO");
        return mp;
    }

    /**
     * 4.6.8.1 手工补录采集值 / 注入超限演示值 → 实时触发报警与虚拟表计重算
     */
    @Transactional
    public Map<String, Object> ingestTelemetry(String pointCode, BigDecimal rawValue, String sourceType) {
        IotMeterPoint mp = meterPointRepository.findByPointCode(pointCode.trim())
                .orElseThrow(() -> new BusinessException(404, "采集点位不存在：" + pointCode));
        LocalDateTime now = LocalDateTime.now();
        BigDecimal calcVal = rawValue.multiply(mp.getRatio() == null ? BigDecimal.ONE : mp.getRatio())
                .setScale(3, RoundingMode.HALF_UP);
        mp.setLatestValue(calcVal);
        mp.setLatestTime(now);
        boolean triggered = checkAndRecordAlarm(mp, calcVal, now);
        meterPointRepository.save(mp);
        saveTelemetryPoint(mp.getPointCode(), rawValue.setScale(3, RoundingMode.HALF_UP), calcVal, now, sourceType);

        // 级联重算所有虚拟表计公式
        List<IotMeterPoint> updatedVirtuals = recomputeVirtualPoints(now, sourceType);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("point", mp);
        res.put("alarmTriggered", triggered);
        res.put("updatedVirtualPoints", updatedVirtuals);
        return res;
    }

    /**
     * 模拟采集一轮实时数据（支持演示按钮一键触发正常采集或超限故障注入）
     */
    @Transactional
    public Map<String, Object> simulateTick(boolean injectFault, String equipmentNo) {
        List<IotMeterPoint> realPoints = meterPointRepository.findByPointType("REAL");
        LocalDateTime now = LocalDateTime.now();
        int alarmsCreated = 0;

        for (IotMeterPoint p : realPoints) {
            if (StringUtils.hasText(equipmentNo) && !"ALL".equalsIgnoreCase(equipmentNo) && !equipmentNo.equals(p.getEquipmentNo())) {
                continue;
            }
            double base = p.getLatestValue() != null && p.getLatestValue().doubleValue() > 0
                    ? p.getLatestValue().doubleValue() : 50.0;
            double next;
            if (injectFault && ("温度".equals(p.getMeterType()) || "振动".equals(p.getMeterType()))) {
                double max = p.getAlarmMax() != null ? p.getAlarmMax().doubleValue() : base * 1.2;
                next = max + ("振动".equals(p.getMeterType()) ? 1.85 : 9.6);
            } else {
                // 在正常工况中心带小幅平滑抖动
                double min = p.getAlarmMin() != null ? p.getAlarmMin().doubleValue() : base * 0.7;
                double max = p.getAlarmMax() != null ? p.getAlarmMax().doubleValue() : base * 1.3;
                double center = (min + max) * 0.52;
                double span = Math.max(0.5, (max - min) * 0.14);
                next = center + ThreadLocalRandom.current().nextDouble(-span, span);
            }
            BigDecimal raw = BigDecimal.valueOf(next).setScale(3, RoundingMode.HALF_UP);
            BigDecimal calc = raw.multiply(p.getRatio() == null ? BigDecimal.ONE : p.getRatio()).setScale(3, RoundingMode.HALF_UP);
            p.setLatestValue(calc);
            p.setLatestTime(now);
            if (checkAndRecordAlarm(p, calc, now)) alarmsCreated++;
            meterPointRepository.save(p);
            saveTelemetryPoint(p.getPointCode(), raw, calc, now, "AUTO");
        }
        recomputeVirtualPoints(now, "AUTO");
        return Map.of("tickTime", now.format(DateTimeFormatter.ofPattern("HH:mm:ss")), "alarmsCreated", alarmsCreated);
    }

    @Transactional
    public IotAlarmLog ackAlarm(Long id, String operatorName) {
        IotAlarmLog log = alarmLogRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "报警记录不存在"));
        log.setAckStatus("ACKED");
        log.setAckBy(operatorName);
        log.setAckTime(LocalDateTime.now());
        return alarmLogRepository.save(log);
    }

    // ==================== 4.6.8.2 多粒度曲线 & 日报/周报/月报统计 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getCurves(List<String> pointCodes, String granularity) {
        List<IotMeterPoint> targets = (pointCodes == null || pointCodes.isEmpty())
                ? meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc().stream().limit(4).toList()
                : pointCodes.stream()
                .map(c -> meterPointRepository.findByPointCode(c.trim()).orElse(null))
                .filter(Objects::nonNull).toList();

        LocalDateTime since = switch (granularity == null ? "HOUR" : granularity.toUpperCase()) {
            case "DAY" -> LocalDateTime.now().minusDays(7);
            case "MONTH" -> LocalDateTime.now().minusDays(30);
            default -> LocalDateTime.now().minusHours(24);
        };
        DateTimeFormatter fmt = "DAY".equalsIgnoreCase(granularity) || "MONTH".equalsIgnoreCase(granularity)
                ? DateTimeFormatter.ofPattern("MM-dd HH:mm")
                : DateTimeFormatter.ofPattern("HH:mm");

        List<Map<String, Object>> series = new ArrayList<>();
        Set<String> timeAxis = new LinkedHashSet<>();

        for (IotMeterPoint mp : targets) {
            List<IotTelemetry> rows = telemetryRepository.findByPointCodeAndCollectTimeAfterOrderByCollectTimeAscIdAsc(mp.getPointCode(), since);
            Map<String, BigDecimal> bucket = new LinkedHashMap<>();
            for (IotTelemetry t : rows) {
                String label = t.getCollectTime().format(fmt);
                timeAxis.add(label);
                bucket.put(label, t.getCalcValue());
            }
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("pointCode", mp.getPointCode());
            s.put("meterName", mp.getMeterName());
            s.put("unit", mp.getUnit());
            s.put("pointType", mp.getPointType());
            s.put("alarmMax", mp.getAlarmMax());
            s.put("dataMap", bucket);
            series.add(s);
        }

        List<String> xAxis = new ArrayList<>(timeAxis);
        for (Map<String, Object> s : series) {
            @SuppressWarnings("unchecked")
            Map<String, BigDecimal> dm = (Map<String, BigDecimal>) s.remove("dataMap");
            List<BigDecimal> vals = xAxis.stream().map(x -> dm.getOrDefault(x, null)).toList();
            s.put("values", vals);
        }
        return Map.of("xAxis", xAxis, "series", series);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStatisticalReport(String equipmentNo, String period) {
        List<IotMeterPoint> points = StringUtils.hasText(equipmentNo) && !"ALL".equalsIgnoreCase(equipmentNo)
                ? meterPointRepository.findByEquipmentNoOrderByPointTypeAscIdAsc(equipmentNo)
                : meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();

        LocalDateTime since = switch (period == null ? "DAILY" : period.toUpperCase()) {
            case "WEEKLY" -> LocalDateTime.now().minusDays(7);
            case "MONTHLY" -> LocalDateTime.now().minusDays(30);
            default -> LocalDateTime.now().minusHours(24);
        };

        List<Map<String, Object>> rows = new ArrayList<>();
        for (IotMeterPoint mp : points) {
            List<IotTelemetry> list = telemetryRepository.findByPointCodeAndCollectTimeAfterOrderByCollectTimeAscIdAsc(mp.getPointCode(), since);
            double avg = list.stream().mapToDouble(t -> t.getCalcValue().doubleValue()).average()
                    .orElse(mp.getLatestValue() == null ? 0 : mp.getLatestValue().doubleValue());
            double max = list.stream().mapToDouble(t -> t.getCalcValue().doubleValue()).max()
                    .orElse(mp.getLatestValue() == null ? 0 : mp.getLatestValue().doubleValue());
            double min = list.stream().mapToDouble(t -> t.getCalcValue().doubleValue()).min()
                    .orElse(mp.getLatestValue() == null ? 0 : mp.getLatestValue().doubleValue());
            long exceedCount = list.stream().filter(t -> isOutOfRange(mp, t.getCalcValue())).count();

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("equipmentNo", mp.getEquipmentNo());
            r.put("pointCode", mp.getPointCode());
            r.put("meterName", mp.getMeterName());
            r.put("meterType", mp.getMeterType());
            r.put("pointType", mp.getPointType());
            r.put("unit", mp.getUnit());
            r.put("sampleCount", list.size());
            r.put("avgValue", BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            r.put("maxValue", BigDecimal.valueOf(max).setScale(2, RoundingMode.HALF_UP));
            r.put("minValue", BigDecimal.valueOf(min).setScale(2, RoundingMode.HALF_UP));
            r.put("latestValue", mp.getLatestValue());
            r.put("exceedCount", exceedCount);
            rows.add(r);
        }
        return Map.of("period", period == null ? "DAILY" : period.toUpperCase(), "rows", rows);
    }

    @Transactional(readOnly = true)
    public byte[] exportReportCsv(String equipmentNo, String period) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) getStatisticalReport(equipmentNo, period).get("rows");
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("重庆水泵厂远程设备在线统计报表(").append(period).append(")\n");
        sb.append("设备编号,点位编码,表计名称,类型,单位,样本数,平均值,最大值,最小值,当前值,超限次数\n");
        for (Map<String, Object> r : rows) {
            sb.append(r.get("equipmentNo")).append(',')
                    .append(r.get("pointCode")).append(',')
                    .append(r.get("meterName")).append(',')
                    .append(r.get("meterType")).append(',')
                    .append(r.get("unit")).append(',')
                    .append(r.get("sampleCount")).append(',')
                    .append(r.get("avgValue")).append(',')
                    .append(r.get("maxValue")).append(',')
                    .append(r.get("minValue")).append(',')
                    .append(r.get("latestValue")).append(',')
                    .append(r.get("exceedCount")).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==================== 4.6.8.3 规则引擎专家故障诊断 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> runExpertDiagnosis(String equipmentNo) {
        List<IotMeterPoint> points = StringUtils.hasText(equipmentNo) && !"ALL".equalsIgnoreCase(equipmentNo)
                ? meterPointRepository.findByEquipmentNoOrderByPointTypeAscIdAsc(equipmentNo)
                : meterPointRepository.findAllByOrderByEquipmentNoAscPointTypeAscIdAsc();

        int score = 100;
        List<Map<String, String>> findings = new ArrayList<>();

        for (IotMeterPoint p : points) {
            if (p.getLatestValue() == null) continue;
            double v = p.getLatestValue().doubleValue();
            boolean overMax = p.getAlarmMax() != null && v > p.getAlarmMax().doubleValue();
            boolean underMin = p.getAlarmMin() != null && v < p.getAlarmMin().doubleValue();

            if (overMax || underMin) {
                score -= 22;
                String title;
                String advice;
                switch (p.getMeterType()) {
                    case "温度" -> {
                        title = "轴承/密封腔温升超限（当前 " + v + p.getUnit() + "）";
                        advice = "疑似润滑油路堵塞、轴向推力平衡盘磨损或机械密封干磨，建议立即复查冷却水压并安排4S轴承拆检。";
                    }
                    case "振动" -> {
                        title = "泵组机械振动烈度超标（当前 " + v + p.getUnit() + "）";
                        advice = "高频振动指向转子动平衡偏移、联轴器对中超差或汽蚀冲击，建议降低出口阀开度并预约现场激光对中。";
                    }
                    case "压力" -> {
                        title = overMax ? "出口憋压超限（" + v + p.getUnit() + "）" : "扬程/压差异常跌落（" + v + p.getUnit() + "）";
                        advice = overMax ? "检查出口逆止阀/最小流量回流阀是否卡阻。" : "疑似口环磨损、叶轮汽蚀或入口滤网压差过高，建议安排反冲洗与性能复测。";
                    }
                    default -> {
                        title = p.getMeterName() + "指标偏离阈值（" + v + p.getUnit() + "）";
                        advice = "请结合运行趋势曲线核查传感器倍率及工况负载变化。";
                    }
                }
                findings.add(Map.of("severity", "CRITICAL", "pointCode", p.getPointCode(), "title", title, "advice", advice));
            }
        }

        if (findings.isEmpty()) {
            findings.add(Map.of(
                    "severity", "NORMAL",
                    "pointCode", "ALL",
                    "title", "水泵核心水力与机械状态全面受控",
                    "advice", "流量、压差、轴承温升与振动烈度均位于最优高效区，建议按4S既定周期执行预防性点检。"
            ));
        }

        List<AsExperience> matchedCases = experienceRepository.findAll().stream().limit(3).toList();
        int finalScore = Math.max(25, score);
        String healthLevel = finalScore >= 85 ? "健康优良" : finalScore >= 65 ? "亚健康预警" : "高危需立即停机检修";

        return Map.of(
                "equipmentNo", StringUtils.hasText(equipmentNo) ? equipmentNo : "ALL",
                "healthScore", finalScore,
                "healthLevel", healthLevel,
                "findings", findings,
                "recommendedCases", matchedCases,
                "diagnosedAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        );
    }

    // ==================== 内部工具：虚拟表计表达式解析器与阈值检查 ====================

    private List<IotMeterPoint> recomputeVirtualPoints(LocalDateTime ts, String sourceType) {
        List<IotMeterPoint> virtuals = meterPointRepository.findByPointType("VIRTUAL");
        Map<String, Double> env = buildLatestEnv();
        List<IotMeterPoint> updated = new ArrayList<>();
        for (IotMeterPoint vp : virtuals) {
            if (!StringUtils.hasText(vp.getFormulaExpr())) continue;
            try {
                double val = evalExpression(vp.getFormulaExpr(), env);
                BigDecimal bd = BigDecimal.valueOf(val).setScale(3, RoundingMode.HALF_UP);
                vp.setLatestValue(bd);
                vp.setLatestTime(ts);
                checkAndRecordAlarm(vp, bd, ts);
                meterPointRepository.save(vp);
                saveTelemetryPoint(vp.getPointCode(), bd, bd, ts, sourceType);
                env.put(vp.getPointCode(), val);
                updated.add(vp);
            } catch (Exception ignored) {
                // 跳过无效变量公式
            }
        }
        return updated;
    }

    private Map<String, Double> buildLatestEnv() {
        Map<String, Double> env = new HashMap<>();
        for (IotMeterPoint p : meterPointRepository.findAll()) {
            env.put(p.getPointCode(), p.getLatestValue() != null ? p.getLatestValue().doubleValue() : 0.0);
        }
        return env;
    }

    private boolean isOutOfRange(IotMeterPoint mp, BigDecimal val) {
        if (val == null) return false;
        if (mp.getAlarmMax() != null && val.compareTo(mp.getAlarmMax()) > 0) return true;
        return mp.getAlarmMin() != null && val.compareTo(mp.getAlarmMin()) < 0;
    }

    private boolean checkAndRecordAlarm(IotMeterPoint mp, BigDecimal val, LocalDateTime ts) {
        boolean bad = isOutOfRange(mp, val);
        mp.setAlarmActive(bad);
        if (bad) {
            IotAlarmLog alarm = new IotAlarmLog();
            alarm.setPointCode(mp.getPointCode());
            alarm.setMeterName(mp.getMeterName());
            alarm.setEquipmentNo(mp.getEquipmentNo());
            alarm.setAlarmValue(val);
            String desc = (mp.getAlarmMax() != null && val.compareTo(mp.getAlarmMax()) > 0)
                    ? "超出上限 " + mp.getAlarmMax() + (mp.getUnit() == null ? "" : mp.getUnit())
                    : "低于下限 " + mp.getAlarmMin() + (mp.getUnit() == null ? "" : mp.getUnit());
            alarm.setThresholdDesc(desc);
            alarm.setSeverity("CRITICAL");
            alarm.setAlarmTime(ts);
            alarm.setAckStatus("UNACKED");
            alarmLogRepository.save(alarm);
        }
        return bad;
    }

    private void saveTelemetryPoint(String pointCode, BigDecimal raw, BigDecimal calc, LocalDateTime ts, String sourceType) {
        IotTelemetry tel = new IotTelemetry();
        tel.setPointCode(pointCode);
        tel.setCollectTime(ts);
        tel.setRawValue(raw);
        tel.setCalcValue(calc);
        tel.setSourceType(sourceType);
        telemetryRepository.save(tel);
    }

    /**
     * 安全递归下降四则运算表达式解析器（支持 + - * / ( ) 与点位变量名，无脚本注入风险）
     */
    public double evalExpression(String expr, Map<String, Double> vars) {
        if (!StringUtils.hasText(expr)) throw new BusinessException("公式表达式为空");
        return new ExprParser(expr.trim(), vars).parse();
    }

    private static final class ExprParser {
        private final String s;
        private final Map<String, Double> vars;
        private int pos = 0;

        ExprParser(String s, Map<String, Double> vars) {
            this.s = s;
            this.vars = vars;
        }

        double parse() {
            double v = parseExpr();
            skipWs();
            if (pos < s.length()) throw new BusinessException("公式语法错误，未知符号位于位置 " + pos + ": " + s.substring(pos));
            if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
            return v;
        }

        private double parseExpr() {
            double v = parseTerm();
            while (true) {
                skipWs();
                if (eat('+')) v += parseTerm();
                else if (eat('-')) v -= parseTerm();
                else return v;
            }
        }

        private double parseTerm() {
            double v = parseFactor();
            while (true) {
                skipWs();
                if (eat('*')) v *= parseFactor();
                else if (eat('/')) {
                    double d = parseFactor();
                    v = Math.abs(d) < 1e-9 ? 0.0 : v / d;
                } else return v;
            }
        }

        private double parseFactor() {
            skipWs();
            if (eat('+')) return parseFactor();
            if (eat('-')) return -parseFactor();
            if (eat('(')) {
                double v = parseExpr();
                skipWs();
                if (!eat(')')) throw new BusinessException("公式缺少右括号");
                return v;
            }
            int start = pos;
            if (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
                while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
                return Double.parseDouble(s.substring(start, pos));
            }
            if (pos < s.length() && (Character.isLetter(s.charAt(pos)) || s.charAt(pos) == '_')) {
                while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_')) pos++;
                String name = s.substring(start, pos);
                return vars.getOrDefault(name, 0.0);
            }
            throw new BusinessException("公式解析失败：" + s);
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private boolean eat(char ch) {
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ch) {
                pos++;
                return true;
            }
            return false;
        }
    }
}
