package com.cqpb.servmarket.member3.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ArDtos {

    public record DueDateUpdateRequest(
            @NotNull(message = "应付时间不能为空") LocalDate dueDate,
            String ownerName,
            @NotBlank(message = "调整原因不能为空") String reason
    ) {}

    public record ReceiptCreateRequest(
            @NotNull(message = "请选择合同") Long contractId,
            @NotNull(message = "到款时间不能为空") LocalDate receiveDate,
            @NotNull @Positive(message = "到款金额必须大于0") BigDecimal receiveAmount,
            String paymentMethod,
            String remark
    ) {}

    public record RemindAckRequest(
            String ackNote
    ) {}
}
