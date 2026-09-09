package com.mall.user.storage;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PostPolicy;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class MinioObjectStorageGateway implements ObjectStorageGateway {

    private final MinioClient internalClient;
    private final MinioClient publicClient;
    private final String bucket;
    private final String publicEndpoint;

    public MinioObjectStorageGateway(
            final MinioClient minioClient,
            final String bucket,
            final String publicEndpoint) {
        this(minioClient, minioClient, bucket, publicEndpoint);
    }

    @Autowired
    public MinioObjectStorageGateway(
            @Qualifier("minioInternalClient") final MinioClient internalClient,
            @Qualifier("minioPublicClient") final MinioClient publicClient,
            @Value("${mall.storage.minio.bucket:mall-user-assets}") final String bucket,
            @Value("${mall.storage.minio.public-endpoint:}") final String publicEndpoint) {
        this.internalClient = internalClient;
        this.publicClient = publicClient;
        this.bucket = requireText(bucket, "MinIO bucket must be configured");
        this.publicEndpoint = trimTrailingSlash(requireText(
                publicEndpoint, "MinIO public endpoint must be configured"));
    }

    @PostConstruct
    public void initializeBucket() {
        try {
            if (!internalClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                internalClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("MinIO bucket is unavailable: " + bucket, exception);
        }
    }

    @Override
    public UploadTicket createPresignedPost(
            final String objectKey,
            final String contentType,
            final long maxSize,
            final Duration validFor) {
        try {
            final PostPolicy policy = new PostPolicy(bucket, ZonedDateTime.now().plus(validFor));
            policy.addEqualsCondition("key", objectKey);
            policy.addEqualsCondition("Content-Type", contentType);
            policy.addContentLengthRangeCondition(1, maxSize);
            final Map<String, String> formData = publicClient.getPresignedPostFormData(policy);
            return new UploadTicket(publicEndpoint + "/" + bucket, Map.copyOf(formData));
        } catch (Exception exception) {
            throw storageFailure("生成上传凭证失败", exception);
        }
    }

    @Override
    public ObjectMetadata statObject(final String objectKey) {
        try {
            final StatObjectResponse response = internalClient.statObject(
                    StatObjectArgs.builder().bucket(bucket).object(objectKey).build());
            return new ObjectMetadata(response.size(), response.contentType(), response.etag());
        } catch (Exception exception) {
            throw storageFailure("读取上传对象失败", exception);
        }
    }

    @Override
    public String createPresignedGet(final String objectKey, final Duration validFor) {
        try {
            return publicClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(objectKey)
                    .expiry(Math.toIntExact(validFor.toSeconds()), TimeUnit.SECONDS)
                    .build());
        } catch (Exception exception) {
            throw storageFailure("生成文件访问地址失败", exception);
        }
    }

    private static String requireText(final String value, final String message) {
        if (value == null || value.isBlank()) throw new IllegalStateException(message);
        return value.trim();
    }

    private static String trimTrailingSlash(final String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static BusinessException storageFailure(final String message, final Exception cause) {
        return new BusinessException(CommonErrorCode.SYSTEM_ERROR, message + ": " + cause.getClass().getSimpleName());
    }
}
