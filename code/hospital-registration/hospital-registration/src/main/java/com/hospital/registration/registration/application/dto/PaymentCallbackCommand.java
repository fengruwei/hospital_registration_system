package com.hospital.registration.registration.application.dto;

import com.hospital.registration.common.enums.PaymentCallbackResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 支付结果回调命令。
 */
@Data
public class PaymentCallbackCommand {

    @NotBlank(message = "支付单号不能为空")
    @Size(max = 32, message = "支付单号不能超过 32 位")
    private String outTradeNo;

    @NotNull(message = "支付结果不能为空")
    private PaymentCallbackResult result;
}
