package com.mall.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.common.security.MallLoginUser;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.user.service.UserFileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserFileController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserFileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserFileService userFileService;

    @Test
    void createImageUpload_usesAuthenticatedPresignEndpoint() throws Exception {
        mockMvc.perform(post("/api/user/files/images/presign")
                        .contentType("application/json")
                        .content("""
                                {
                                  "fileName": "proof.jpg",
                                  "fileSize": 128,
                                  "contentType": "image/jpeg",
                                  "bizType": "USER_AFTERSALE_PROOF",
                                  "bizNo": "819423",
                                  "idempotentKey": "upload-1"
                                }
                                """)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                new MallLoginUser(740001L, "tester", "user"), null,
                                java.util.List.of(new SimpleGrantedAuthority("user:file:upload"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    void getFile_redirectsToShortLivedObjectStorageUrl() throws Exception {
        when(userFileService.createDownloadUrl("UF202609020001", 740001L))
                .thenReturn("https://mall.example.com/objects/mall-user-assets/proof.jpg?signature=1");

        mockMvc.perform(get("/api/user/files/UF202609020001")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                new MallLoginUser(740001L, "tester", "user"), null,
                                java.util.List.of(new SimpleGrantedAuthority("user:file:read"))))))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "https://mall.example.com/objects/mall-user-assets/proof.jpg?signature=1"));
    }
}
