package com.mall.aftersale.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.BeanWrapperImpl;

class AfterSaleConvertTest {

    @Test
    void exposesCurrentRefundNoSoCallersCanCorrelateTheRequestedRefund() {
        final AfsAfterSale entity = new AfsAfterSale();
        entity.setCurrentRefundNo("RF-SBX-1001");

        final AfterSaleDTO dto = Mappers.getMapper(AfterSaleConvert.class).toAfterSaleDTO(entity);

        assertEquals("RF-SBX-1001", new BeanWrapperImpl(dto).getPropertyValue("currentRefundNo"));
    }
}
