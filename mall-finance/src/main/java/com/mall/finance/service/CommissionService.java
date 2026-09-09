package com.mall.finance.service;

import com.mall.api.finance.dto.CommissionDetailDTO;
import com.mall.api.finance.dto.SplitFlowDTO;
import com.mall.api.finance.vo.CommissionDetailQueryVO;
import com.mall.api.finance.vo.SplitFlowQueryVO;
import com.mall.common.page.PageResult;
import java.math.BigDecimal;

public interface CommissionService {

    PageResult<CommissionDetailDTO> pageCommissionDetails(CommissionDetailQueryVO query);

    CommissionDetailDTO getCommissionDetail(Long id);

    PageResult<SplitFlowDTO> pageSplitFlows(SplitFlowQueryVO query);

    SplitFlowDTO getSplitFlow(Long id);

    int clawbackByOrderItem(Long orderId, Long orderItemId, Long refundQty, BigDecimal refundAmount,
            String refundNo, String idempotentKey);

    /** Finalizes commission split after the order reaches completed state. */
    int settleCompletedOrder(Long orderId, String idempotentKey);

    /** Retries failed split flows inside the Finance state machine. */
    int retryFailedSplits(String idempotentKey);
}
