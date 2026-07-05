package com.mall.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.user.service.UserFileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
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
    void uploadImage_success() throws Exception {
        final UserFileAssetDTO dto = new UserFileAssetDTO();
        dto.setFileAssetId(819900L);
        dto.setFileNo("UF202607050001");
        dto.setFileName("proof.jpg");
        dto.setFileUrl("/api/user/files/UF202607050001");
        dto.setFileSize(128L);
        dto.setFileType("jpg");
        when(userFileService.uploadImage(any(), eq(740001L), eq("USER_REVIEW_IMAGE"), eq("819423"))).thenReturn(dto);

        final MockMultipartFile file = new MockMultipartFile("file", "proof.jpg", "image/jpeg", "image".getBytes());

        mockMvc.perform(multipart("/api/user/files/images")
                        .file(file)
                        .param("userId", "740001")
                        .param("bizType", "USER_REVIEW_IMAGE")
                        .param("bizNo", "819423")
                        .with(user("tester").authorities(() -> "user:file:upload")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.fileNo").value("UF202607050001"))
                .andExpect(jsonPath("$.data.fileUrl").value("/api/user/files/UF202607050001"));
    }
}
