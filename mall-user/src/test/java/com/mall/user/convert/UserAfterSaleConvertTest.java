package com.mall.user.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.user.entity.AfsAfterSale;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.BeanWrapperImpl;

class UserAfterSaleConvertTest {

    @Test
    void keepsCurrentRefundNoWhenBuyerRefreshesAfterSaleDetails() {
        final AfsAfterSale entity = new AfsAfterSale();
        new BeanWrapperImpl(entity).setPropertyValue("currentRefundNo", "RF-SBX-1002");

        final AfterSaleDTO dto = Mappers.getMapper(UserConvert.class).toAfterSaleDTO(entity);

        assertEquals("RF-SBX-1002", new BeanWrapperImpl(dto).getPropertyValue("currentRefundNo"));
    }
}
