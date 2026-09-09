package com.mall.user.storage;

import java.time.Duration;
import java.util.Map;

public interface ObjectStorageGateway {

    UploadTicket createPresignedPost(String objectKey, String contentType, long maxSize, Duration validFor);

    ObjectMetadata statObject(String objectKey);

    String createPresignedGet(String objectKey, Duration validFor);

    record UploadTicket(String uploadUrl, Map<String, String> formData) {
    }

    record ObjectMetadata(long size, String contentType, String etag) {
    }
}
