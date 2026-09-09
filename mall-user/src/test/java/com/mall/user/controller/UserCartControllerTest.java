package com.mall.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.user.dto.UserCartItemDTO;
import com.mall.common.page.PageResult;
import com.mall.common.security.MallLoginUser;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.user.service.UserCartService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserCartController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserCartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserCartService userCartService;

    @Test
    void pageCartItems_success() throws Exception {
        final UserCartItemDTO itemDTO = new UserCartItemDTO();
        itemDTO.setId(760001L);
        itemDTO.setProductName("测试红富士苹果");
        when(userCartService.pageCartItems(eq(740001L), any())).thenReturn(PageResult.of(1L, List.of(itemDTO)));

        mockMvc.perform(get("/api/user/cart/items")
                        .with(authentication(mallSubject("user:cart:view"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].productName").value("测试红富士苹果"));
    }

    @Test
    void addCartItem_success() throws Exception {
        final UserCartItemDTO itemDTO = new UserCartItemDTO();
        itemDTO.setId(760001L);
        itemDTO.setQty(3L);
        when(userCartService.addCartItem(eq(740001L), any())).thenReturn(itemDTO);

        mockMvc.perform(post("/api/user/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cityId\":440100,\"stationId\":720001,"
                                + "\"periodId\":755002,\"productId\":751001,\"skuId\":752001,\"qty\":1}")
                        .with(authentication(mallSubject("user:cart:add"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.qty").value("3"));
    }

    @Test
    void addCartItem_invalidQty_returnParamError() throws Exception {
        mockMvc.perform(post("/api/user/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cityId\":440100,\"stationId\":720001,"
                                + "\"periodId\":755002,\"productId\":751001,\"skuId\":752001,\"qty\":0}")
                        .with(authentication(mallSubject("user:cart:add"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    void removeCartItem_success() throws Exception {
        final UserCartItemDTO itemDTO = new UserCartItemDTO();
        itemDTO.setId(760001L);
        itemDTO.setValidStatus(2L);
        when(userCartService.removeCartItem(eq(760001L), eq(740001L), any())).thenReturn(itemDTO);

        mockMvc.perform(delete("/api/user/cart/items/760001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(authentication(mallSubject("user:cart:remove"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.validStatus").value("2"));
    }

    @Test
    void productionRejectsClientUserIdWithoutMallSubject() throws Exception {
        final String previous = System.getProperty("spring.profiles.active");
        System.setProperty("spring.profiles.active", "prod");
        try {
            mockMvc.perform(get("/api/user/cart/items")
                            .param("userId", "740001")
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                    .user("tester").authorities(() -> "user:cart:view")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("401"));
            verifyNoInteractions(userCartService);
        } finally {
            if (previous == null) {
                System.clearProperty("spring.profiles.active");
            } else {
                System.setProperty("spring.profiles.active", previous);
            }
        }
    }

    @Test
    void authenticatedSubjectOverridesTamperedClientUserId() throws Exception {
        final MallLoginUser subject = new MallLoginUser(740001L, "tester", "user");
        final var auth = new UsernamePasswordAuthenticationToken(subject, null,
                List.of(new SimpleGrantedAuthority("user:cart:view")));
        when(userCartService.pageCartItems(eq(740001L), any())).thenReturn(PageResult.of(0L, List.of()));

        mockMvc.perform(get("/api/user/cart/items")
                        .param("userId", "740002")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        verify(userCartService).pageCartItems(eq(740001L), any());
    }

    private UsernamePasswordAuthenticationToken mallSubject(final String authority) {
        final MallLoginUser subject = new MallLoginUser(740001L, "tester", "user");
        return new UsernamePasswordAuthenticationToken(subject, null,
                List.of(new SimpleGrantedAuthority(authority)));
    }
}
