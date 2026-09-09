package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.api.user.dto.UserFileUploadTicketDTO;
import com.mall.api.user.vo.UserFilePresignVO;
import com.mall.common.exception.BusinessException;
import com.mall.user.entity.SysFileAsset;
import com.mall.user.mapper.SysFileAssetMapper;
import com.mall.user.storage.ObjectStorageGateway;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserFileServiceImplTest {

    @Mock
    private SysFileAssetMapper fileAssetMapper;

    @Mock
    private ObjectStorageGateway objectStorageGateway;

    @Captor
    private ArgumentCaptor<SysFileAsset> assetCaptor;

    private UserFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserFileServiceImpl(fileAssetMapper, objectStorageGateway);
    }

    @Test
    void createImageUpload_persistsPendingAssetAndReturnsPresignedPost() {
        final UserFilePresignVO request = new UserFilePresignVO();
        request.setFileName("proof.jpg");
        request.setFileSize(128L);
        request.setContentType("image/jpeg");
        request.setBizType("USER_AFTERSALE_PROOF");
        request.setBizNo("819423");
        request.setIdempotentKey("upload-1");
        when(fileAssetMapper.selectList(any())).thenReturn(List.of());
        when(objectStorageGateway.createPresignedPost(any(), eq("image/jpeg"), eq(5L * 1024L * 1024L), any()))
                .thenReturn(new ObjectStorageGateway.UploadTicket(
                        "https://mall.example.com/objects/mall-user-assets",
                        Map.of("key", "users/740001/pending.jpg", "policy", "signed-policy")));
        when(fileAssetMapper.insert(assetCaptor.capture())).thenReturn(1);

        final UserFileUploadTicketDTO result = service.createImageUpload(request, 740001L);

        assertEquals("https://mall.example.com/objects/mall-user-assets", result.getUploadUrl());
        assertEquals("signed-policy", result.getFormData().get("policy"));
        assertEquals(0L, assetCaptor.getValue().getStatus());
        assertEquals("upload-1", assetCaptor.getValue().getUploadRequestKey());
        assertEquals(740001L, assetCaptor.getValue().getUploaderAccountId());
    }

    @Test
    void completeImageUpload_activatesOnlyMatchingObjectMetadata() {
        final SysFileAsset pending = new SysFileAsset();
        pending.setId(9001L);
        pending.setFileNo("UF202609020001");
        pending.setFileName("proof.jpg");
        pending.setFileUrl("/api/user/files/UF202609020001");
        pending.setFileSize(128L);
        pending.setFileType("jpg");
        pending.setUploaderAccountId(740001L);
        pending.setStatus(0L);
        pending.setObjectKey("users/740001/20260902/UF202609020001.jpg");
        pending.setContentType("image/jpeg");
        pending.setUploadRequestKey("upload-1");
        when(fileAssetMapper.selectList(any())).thenReturn(List.of(pending));
        when(objectStorageGateway.statObject(pending.getObjectKey()))
                .thenReturn(new ObjectStorageGateway.ObjectMetadata(128L, "image/jpeg", "etag-1"));
        when(fileAssetMapper.updateById(any(SysFileAsset.class))).thenReturn(1);

        final UserFileAssetDTO result = service.completeImageUpload(
                pending.getFileNo(), "complete-1", 740001L);

        assertEquals(pending.getFileNo(), result.getFileNo());
        assertEquals(1L, pending.getStatus());
        assertEquals("etag-1", pending.getObjectEtag());
        verify(fileAssetMapper).updateById(pending);
    }

}
