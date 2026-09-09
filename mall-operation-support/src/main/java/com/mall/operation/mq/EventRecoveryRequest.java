package com.mall.operation.mq;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EventRecoveryRequest(
        @NotBlank(message = "恢复原因不能为空")
        @Size(max = 500, message = "恢复原因不能超过500个字符")
        String reason) {
}
