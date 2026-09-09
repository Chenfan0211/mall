package com.mall.user.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import io.minio.MinioClient;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MinioObjectStorageGatewayTest {

    @Test
    void createPresignedPost_returnsPublicUploadUrlAndSignedFormFields() throws Exception {
        final MinioClient client = mock(MinioClient.class);
        when(client.getPresignedPostFormData(any())).thenReturn(Map.of(
                "key", "users/740001/proof.jpg",
                "policy", "signed-policy"));
        final MinioObjectStorageGateway gateway = new MinioObjectStorageGateway(
                client, "mall-user-assets", "https://mall.example.com/objects");

        final ObjectStorageGateway.UploadTicket result = gateway.createPresignedPost(
                "users/740001/proof.jpg", "image/jpeg", 5L * 1024L * 1024L, Duration.ofMinutes(10));

        assertEquals("https://mall.example.com/objects/mall-user-assets", result.uploadUrl());
        assertEquals("signed-policy", result.formData().get("policy"));
    }

    @Test
    void createPresignedGet_returnsUrlSignedByPublicEndpointClientWithoutHostReplacement() throws Exception {
        final MinioClient internalClient = mock(MinioClient.class);
        final MinioClient publicClient = mock(MinioClient.class);
        when(publicClient.getPresignedObjectUrl(any()))
                .thenReturn("https://mall.example.com/mall-user-assets/proof.jpg?X-Amz-Signature=valid");
        final MinioObjectStorageGateway gateway = new MinioObjectStorageGateway(
                internalClient, publicClient, "mall-user-assets", "https://mall.example.com");

        final String result = gateway.createPresignedGet("proof.jpg", Duration.ofMinutes(5));

        assertEquals("https://mall.example.com/mall-user-assets/proof.jpg?X-Amz-Signature=valid", result);
    }

    @Test
    void initializeBucket_createsMissingPrivateBucket() throws Exception {
        final MinioClient internalClient = mock(MinioClient.class);
        when(internalClient.bucketExists(any())).thenReturn(false);
        final MinioObjectStorageGateway gateway = new MinioObjectStorageGateway(
                internalClient, mock(MinioClient.class), "mall-user-assets", "https://mall.example.com");

        gateway.initializeBucket();

        verify(internalClient).makeBucket(any());
    }
}
