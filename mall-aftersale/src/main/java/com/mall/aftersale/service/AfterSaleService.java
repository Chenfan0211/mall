package com.mall.aftersale.service;

import com.mall.api.aftersale.dto.AfterSaleAuditLogDTO;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.vo.AfterSaleQueryVO;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;
import com.mall.api.aftersale.vo.AfterSaleReservationReceiptVO;
import com.mall.common.page.PageResult;
import java.util.List;

public interface AfterSaleService {

    PageResult<AfterSaleDTO> pageAfterSales(AfterSaleQueryVO query);

    AfterSaleDTO getAfterSale(Long id);

    List<AfterSaleAuditLogDTO> listAuditLogs(Long afterSaleId);

    AfterSaleDTO approveAfterSale(Long id);

    AfterSaleDTO rejectAfterSale(Long id);

    AfterSaleDTO requestRefund(Long id, AfterSaleRefundVO request);

    AfterSaleDTO retryRefund(Long id, AfterSaleRefundVO request);

    AfterSaleDTO markRefundResult(Long id, String refundNo, boolean success, String failReason);

    AfterSaleDTO recordReservationReceipt(Long id, AfterSaleReservationReceiptVO request);
}
