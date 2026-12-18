package com.cqpb.servmarket.member4.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member4.dto.AfterSalesDtos;
import com.cqpb.servmarket.member4.entity.*;
import com.cqpb.servmarket.member4.service.IotMonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Tag(name = "04-成员4：远程设备状态采集、实时监视报警与专家诊断(4.6.8)")
@RestController
@RequestMapping("/api/member4/iot")
public class Member4IotController {

    private final IotMonitorService iotService;
    private final SysUserRepository userRepository;

    public Member4IotController(IotMonitorService iotService, SysUserRepository userRepository) {
        this.iotService = iotService;
        this.userRepository = userRepository;
    }

    @Operation(summary = "获取空间模型树、实时表计点位、分析模型与最新报警")
    @GetMapping("/realtime")
    public ApiResponse<Map<String, Object>> realtime(@RequestParam(defaultValue = "ALL") String equipmentNo) {
        return ApiResponse.ok(iotService.getRealtimeOverview(equipmentNo));
    }

    @Operation(summary = "新增空间模型节点（公司→区域→水泵→表计）")
    @PostMapping("/space-nodes")
    public ApiResponse<IotSpaceNode> createSpaceNode(@Valid @RequestBody AfterSalesDtos.SpaceNodeCreateRequest req) {
        return ApiResponse.ok("空间模型节点已创建", iotService.createSpaceNode(req));
    }

    @Operation(summary = "新增表计与点位绑定（支持实点与虚拟公式表计）")
    @PostMapping("/points")
    public ApiResponse<IotMeterPoint> createPoint(@Valid @RequestBody AfterSalesDtos.MeterPointSaveRequest req) {
        return ApiResponse.ok("表计点位已配置", iotService.createMeterPoint(req));
    }

    @Operation(summary = "修改虚拟表计计算公式并实时重算生效")
    @PutMapping("/points/{id}/formula")
    public ApiResponse<IotMeterPoint> updateFormula(@PathVariable Long id,
                                                    @Valid @RequestBody AfterSalesDtos.FormulaUpdateRequest req) {
        return ApiResponse.ok("虚拟表计公式已实时生效", iotService.updateVirtualFormula(id, req));
    }

    @Operation(summary = "手动补录采集点位值（支持超限注入与虚拟表计联动重算）")
    @PostMapping("/telemetry/manual")
    public ApiResponse<Map<String, Object>> manualTelemetry(@Valid @RequestBody AfterSalesDtos.ManualTelemetryRequest req) {
        return ApiResponse.ok("采集数据已写入并联动重算", iotService.ingestTelemetry(req.pointCode(), req.rawValue(), "MANUAL"));
    }

    @Operation(summary = "触发一轮实时采集（支持injectFault=true一键演示超限报警）")
    @PostMapping("/simulate")
    public ApiResponse<Map<String, Object>> simulate(
            @RequestParam(defaultValue = "false") boolean injectFault,
            @RequestParam(defaultValue = "ALL") String equipmentNo) {
        return ApiResponse.ok(injectFault ? "已注入模拟超限故障并触发实时报警" : "已完成一轮远程实时采集",
                iotService.simulateTick(injectFault, equipmentNo));
    }

    @Operation(summary = "确认处理超限报警记录")
    @PostMapping("/alarms/{id}/ack")
    public ApiResponse<IotAlarmLog> ackAlarm(@PathVariable Long id, Authentication auth) {
        return ApiResponse.ok("报警已确认", iotService.ackAlarm(id, loadUser(auth).getRealName()));
    }

    @Operation(summary = "查询多点位多粒度趋势曲线（HOUR/DAY/MONTH）")
    @GetMapping("/curves")
    public ApiResponse<Map<String, Object>> curves(
            @RequestParam(required = false) String pointCodes,
            @RequestParam(defaultValue = "HOUR") String granularity) {
        List<String> codes = (pointCodes == null || pointCodes.isBlank())
                ? List.of()
                : Arrays.stream(pointCodes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return ApiResponse.ok(iotService.getCurves(codes, granularity));
    }

    @Operation(summary = "在线统计报表（DAILY日报/WEEKLY周报/MONTHLY月报均值与最值）")
    @GetMapping("/reports")
    public ApiResponse<Map<String, Object>> reports(
            @RequestParam(defaultValue = "ALL") String equipmentNo,
            @RequestParam(defaultValue = "DAILY") String period) {
        return ApiResponse.ok(iotService.getStatisticalReport(equipmentNo, period));
    }

    @Operation(summary = "导出远程监控在线统计报表CSV")
    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "ALL") String equipmentNo,
            @RequestParam(defaultValue = "DAILY") String period) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("cqpb_iot_report_" + period.toLowerCase() + ".csv", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(iotService.exportReportCsv(equipmentNo, period));
    }

    @Operation(summary = "4.6.8.3 专家系统故障诊断（健康评分+根因+匹配4S经验库案例）")
    @GetMapping("/diagnose")
    public ApiResponse<Map<String, Object>> diagnose(@RequestParam(defaultValue = "ALL") String equipmentNo) {
        return ApiResponse.ok(iotService.runExpertDiagnosis(equipmentNo));
    }

    private SysUser loadUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(401, "未找到当前登录用户"));
    }
}
