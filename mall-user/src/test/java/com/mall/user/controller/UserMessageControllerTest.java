package com.mall.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.user.dto.UserMessageDTO;
import com.mall.common.page.PageResult;
import com.mall.common.security.MallLoginUser;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.user.service.UserMessageService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserMessageController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserMessageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserMessageService userMessageService;

    @Test
    void pageMessages_success() throws Exception {
        final UserMessageDTO messageDTO = new UserMessageDTO();
        messageDTO.setId(792101L);
        messageDTO.setTitle("订单待支付");
        when(userMessageService.pageMessages(eq(740001L), any())).thenReturn(PageResult.of(1L, List.of(messageDTO)));

        mockMvc.perform(get("/api/user/messages")
                        .with(authentication(mallSubject("user:message:view"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].title").value("订单待支付"));
    }

    @Test
    void markMessageRead_success() throws Exception {
        when(userMessageService.markMessageRead(eq(792101L), eq(740001L))).thenReturn(new UserMessageDTO());

        mockMvc.perform(put("/api/user/messages/792101/read")
                        .contentType(APPLICATION_JSON)
                        .content("{}")
                        .with(authentication(mallSubject("user:message:read"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void markMessageRead_postMethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/user/messages/792101/read")
                        .param("userId", "740001"))
                .andExpect(status().isMethodNotAllowed());
    }

    private UsernamePasswordAuthenticationToken mallSubject(final String authority) {
        return new UsernamePasswordAuthenticationToken(new MallLoginUser(740001L, "tester", "user"), null,
                List.of(new SimpleGrantedAuthority(authority)));
    }
}
