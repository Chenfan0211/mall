package com.mall.api.contract;

import com.mall.api.user.vo.UserActionVO;
import com.mall.api.user.vo.UserAfterSaleApplyVO;
import com.mall.api.user.vo.UserAfterSaleQueryVO;
import com.mall.api.user.vo.UserArrivalNoticeVO;
import com.mall.api.user.vo.UserCartAddVO;
import com.mall.api.user.vo.UserCartQueryVO;
import com.mall.api.user.vo.UserCartUpdateVO;
import com.mall.api.user.vo.UserCommentSubmitVO;
import com.mall.api.user.vo.UserFavoriteVO;
import com.mall.api.user.vo.UserHomeQueryVO;
import com.mall.api.user.vo.UserMessageQueryVO;
import com.mall.api.user.vo.UserOrderCancelVO;
import com.mall.api.user.vo.UserOrderQueryVO;
import com.mall.api.user.vo.UserOrderSubmitVO;
import com.mall.api.user.vo.UserPickupPersonVO;
import com.mall.api.user.vo.UserProductQueryVO;
import com.mall.api.user.vo.UserProfileQueryVO;
import com.mall.api.user.vo.UserStationApplyVO;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import jakarta.validation.constraints.NotBlank;

class UserSubjectRequestContractTest {

    @Test
    void publicUserRequestsMustNotExposeClientControlledSubjectFields() {
        final List<Class<?>> requestTypes = List.of(
                UserActionVO.class,
                UserAfterSaleApplyVO.class,
                UserAfterSaleQueryVO.class,
                UserArrivalNoticeVO.class,
                UserCartAddVO.class,
                UserCartQueryVO.class,
                UserCartUpdateVO.class,
                UserCommentSubmitVO.class,
                UserFavoriteVO.class,
                UserHomeQueryVO.class,
                UserMessageQueryVO.class,
                UserOrderCancelVO.class,
                UserOrderQueryVO.class,
                UserOrderSubmitVO.class,
                UserPickupPersonVO.class,
                UserProductQueryVO.class,
                UserProfileQueryVO.class,
                UserStationApplyVO.class);

        for (final Class<?> requestType : requestTypes) {
            final List<String> fieldNames = List.of(requestType.getDeclaredFields()).stream()
                    .map(Field::getName)
                    .toList();
            assertFalse(fieldNames.contains("userId"), requestType.getSimpleName() + " must not expose userId");
            assertFalse(fieldNames.contains("legacyUserId"), requestType.getSimpleName() + " must not expose legacyUserId");
        }
    }

    @Test
    void cartAndOrderCommandsMustNotExposeServerDerivedAttributionFields() {
        assertFieldsAbsent(UserCartAddVO.class, "cityId", "productId");
        assertFieldsAbsent(UserOrderSubmitVO.class, "cityId", "regionId", "leaderId");
        assertFieldsAbsent(UserActionVO.class, "cityId");
    }

    @Test
    void afterSaleApplyRequiresIdempotentKey() throws Exception {
        assertTrue(UserAfterSaleApplyVO.class.getDeclaredField("idempotentKey")
                .isAnnotationPresent(NotBlank.class));
    }

    private void assertFieldsAbsent(final Class<?> requestType, final String... forbiddenFields) {
        final List<String> fieldNames = List.of(requestType.getDeclaredFields()).stream()
                .map(Field::getName)
                .toList();
        for (final String forbiddenField : forbiddenFields) {
            assertFalse(fieldNames.contains(forbiddenField),
                    requestType.getSimpleName() + " must not expose " + forbiddenField);
        }
    }
}
