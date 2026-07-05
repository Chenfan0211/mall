package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.common.exception.BusinessException;
import com.mall.user.entity.SysFileAsset;
import com.mall.user.mapper.SysFileAssetMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class UserFileServiceImplTest {

    @TempDir
    private Path tempDir;

    @Mock
    private SysFileAssetMapper fileAssetMapper;

    @Captor
    private ArgumentCaptor<SysFileAsset> assetCaptor;

    private UserFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserFileServiceImpl(fileAssetMapper, tempDir.toString());
    }

    @Test
    void uploadImage_success() {
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "fresh.png",
                "image/png",
                "image-bytes".getBytes(StandardCharsets.UTF_8));
        when(fileAssetMapper.insert(assetCaptor.capture())).thenReturn(1);

        final UserFileAssetDTO result = service.uploadImage(file, 740001L, "USER_REVIEW_IMAGE", "819423");

        assertEquals("fresh.png", result.getFileName());
        assertEquals("png", result.getFileType());
        assertTrue(result.getFileUrl().startsWith("/api/user/files/"));
        assertEquals("USER_REVIEW_IMAGE", assetCaptor.getValue().getBizType());
        assertEquals("819423", assetCaptor.getValue().getBizNo());
    }

    @Test
    void uploadImage_rejectsUnsupportedType() {
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "bad.txt",
                "text/plain",
                "bad".getBytes(StandardCharsets.UTF_8));

        assertThrows(BusinessException.class, () -> service.uploadImage(file, 740001L, "USER_REVIEW_IMAGE", null));
    }

    @Test
    void resolveActiveFile_success() {
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "proof.jpg",
                "image/jpeg",
                "image-bytes".getBytes(StandardCharsets.UTF_8));
        when(fileAssetMapper.insert(assetCaptor.capture())).thenReturn(1);
        final UserFileAssetDTO uploaded = service.uploadImage(file, 740001L, "USER_AFTERSALE_PROOF", "819450");
        final SysFileAsset persisted = assetCaptor.getValue();
        when(fileAssetMapper.selectList(any())).thenReturn(List.of(persisted));

        final Path result = service.resolveActiveFile(uploaded.getFileNo());

        assertTrue(result.getFileName().toString().startsWith(uploaded.getFileNo()));
    }
}
