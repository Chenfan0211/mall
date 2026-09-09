package com.mall.api.finance.command;

import com.mall.api.finance.dto.WithdrawApplyDTO;

/**
 * 跨领域提现写命令。调用方不传账户或主体，Finance 从认证上下文派生。
 */
public interface FinanceWithdrawCommand {

    WithdrawApplyDTO applyWithdraw(WithdrawApplyCommand command);

    WithdrawApplyDTO cancelWithdraw(Long withdrawApplyId);
}
