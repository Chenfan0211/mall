package com.mall.aftersale.service;

import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;

/** 售后到支付域的退款命令端口。 */
public interface PaymentRefundGateway {

    String createRefund(AfsAfterSale afterSale, AfterSaleRefundVO request);

    /** 对同一售后单的失败退款原单执行重试，不得重新创建退款单。 */
    default String retryRefund(final AfsAfterSale afterSale, final AfterSaleRefundVO request) {
        return createRefund(afterSale, request);
    }
}
