package com.mall.finance.service;

import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.command.FinanceWithdrawCommand;
import com.mall.api.finance.vo.DepositRecordQueryVO;
import com.mall.api.finance.vo.WithdrawApplyQueryVO;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.common.page.PageResult;

public interface WithdrawService extends FinanceWithdrawCommand {

    PageResult<WithdrawApplyDTO> pageWithdrawApplies(WithdrawApplyQueryVO query);

    WithdrawApplyDTO getWithdrawApply(Long id);

    WithdrawApplyDTO auditWithdraw(Long id, WithdrawAuditVO request);

    WithdrawApplyDTO executeWithdraw(Long id, WithdrawPayVO request);

    PageResult<DepositRecordDTO> pageDepositRecords(DepositRecordQueryVO query);

    DepositRecordDTO getDepositRecord(Long id);
}
