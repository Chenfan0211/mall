package com.mall.payment.service;

import com.mall.api.payment.vo.PaymentCallbackVO;

/** Payment channel callback verification boundary. Channel-specific adapters can implement this contract. */
public interface PaymentChannelVerifier {

    boolean verify(PaymentCallbackVO callback);
}
