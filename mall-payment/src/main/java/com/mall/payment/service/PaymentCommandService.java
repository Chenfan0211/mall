package com.mall.payment.service;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;

public interface PaymentCommandService {

    PaymentTradeDTO handleCallback(PaymentCallbackVO request);

    PaymentTradeDTO cancel(String payNo, String idempotentKey);

    RefundTradeDTO executeRefund(Long refundId, RefundExecuteVO request);
}
