package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.api.user.dto.UserFileUploadTicketDTO;
import com.mall.api.user.vo.UserFilePresignVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.entity.SysFileAsset;
import com.mall.user.mapper.SysFileAssetMapper;
import com.mall.user.service.UserFileService;
import com.mall.user.storage.ObjectStorageGateway;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class UserFileServiceImpl extends UserReadSupport implements UserFileService {

    private static final long MAX_IMAGE_SIZE = 5L * 1024L * 1024L;
    private static final long ENABLED = 1L;
    private static final long PENDING = 0L;
    private static final Duration UPLOAD_TTL = Duration.ofMinutes(10);
    private static final Duration DOWNLOAD_TTL = Duration.ofMinutes(5);
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_BIZ_TYPES = Set.of("USER_REVIEW_IMAGE", "USER_AFTERSALE_PROOF");
    private static final DateTimeFormatter DATE_PATH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter FILE_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SysFileAssetMapper fileAssetMapper;
    private final ObjectStorageGateway objectStorageGateway;

    @Autowired
    public UserFileServiceImpl(
            final SysFileAssetMapper fileAssetMapper,
            final ObjectStorageGateway objectStorageGateway) {
        this.fileAssetMapper = fileAssetMapper;
        this.objectStorageGateway = objectStorageGateway;
    }

    @Override
    @Transactional
    public UserFileUploadTicketDTO createImageUpload(final UserFilePresignVO request, final Long userId) {
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        if (objectStorageGateway == null) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "对象存储未配置");
        }
        validateImageMetadata(request.getFileName(), request.getFileSize(), request.getContentType(), request.getBizType());
        if (!StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "上传幂等键不能为空");
        }
        final String requestKey = request.getIdempotentKey().trim();
        final SysFileAsset existing = fileAssetMapper.selectList(new LambdaQueryWrapper<SysFileAsset>()
                        .eq(SysFileAsset::getUploaderAccountId, userId)
                        .eq(SysFileAsset::getUploadRequestKey, requestKey)
                        .last("LIMIT 1"))
                .stream().findFirst().orElse(null);
        if (existing != null) {
            return createUploadTicket(existing);
        }

        final LocalDateTime now = LocalDateTime.now();
        final String originalName = Paths.get(request.getFileName()).getFileName().toString();
        final String extension = normalizeExtension(originalName, request.getContentType());
        final String fileNo = "UF" + now.format(FILE_NO_FORMATTER) + IdWorker.getId();
        final String objectKey = "users/" + userId + "/" + now.format(DATE_PATH_FORMATTER) + "/" + fileNo + "." + extension;
        final SysFileAsset asset = new SysFileAsset();
        prepareCreate(asset, IdWorker.getId(), now);
        asset.setFileNo(fileNo);
        asset.setBizType(request.getBizType().trim());
        asset.setBizNo(StringUtils.hasText(request.getBizNo()) ? request.getBizNo().trim() : String.valueOf(userId));
        asset.setFileName(originalName);
        asset.setFileUrl("/api/user/files/" + fileNo);
        asset.setFileSize(request.getFileSize());
        asset.setFileType(extension);
        asset.setUploaderAccountId(userId);
        asset.setStatus(PENDING);
        asset.setUploadRequestKey(requestKey);
        asset.setObjectKey(objectKey);
        asset.setContentType(request.getContentType().trim().toLowerCase(Locale.ROOT));
        asset.setUploadExpiresAt(now.plus(UPLOAD_TTL));
        fileAssetMapper.insert(asset);
        return createUploadTicket(asset);
    }

    @Override
    @Transactional
    public UserFileAssetDTO completeImageUpload(final String fileNo, final String idempotentKey, final Long userId) {
        if (!StringUtils.hasText(fileNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "文件编号和幂等键不能为空");
        }
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        if (objectStorageGateway == null) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "对象存储未配置");
        }
        final SysFileAsset asset = fileAssetMapper.selectList(new LambdaQueryWrapper<SysFileAsset>()
                        .eq(SysFileAsset::getFileNo, fileNo.trim())
                        .eq(SysFileAsset::getUploaderAccountId, userId)
                        .last("LIMIT 1"))
                .stream().findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND, "上传任务不存在"));
        if (ENABLED == asset.getStatus()) {
            return toDTO(asset);
        }
        if (asset.getStatus() == null || asset.getStatus() != PENDING) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "上传任务状态不允许完成");
        }
        if (asset.getUploadExpiresAt() != null && asset.getUploadExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "上传凭证已过期，请重新申请");
        }
        final ObjectStorageGateway.ObjectMetadata metadata = objectStorageGateway.statObject(asset.getObjectKey());
        if (metadata.size() != asset.getFileSize()
                || !asset.getContentType().equalsIgnoreCase(metadata.contentType())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "对象元数据与上传申请不一致");
        }
        asset.setObjectEtag(metadata.etag());
        asset.setStatus(ENABLED);
        asset.setUpdateTime(LocalDateTime.now());
        fileAssetMapper.updateById(asset);
        return toDTO(asset);
    }

    @Override
    public String createDownloadUrl(final String fileNo, final Long userId) {
        if (!StringUtils.hasText(fileNo) || userId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        if (objectStorageGateway == null) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "对象存储未配置");
        }
        final SysFileAsset asset = fileAssetMapper.selectList(new LambdaQueryWrapper<SysFileAsset>()
                        .eq(SysFileAsset::getFileNo, fileNo.trim())
                        .eq(SysFileAsset::getUploaderAccountId, userId)
                        .eq(SysFileAsset::getStatus, ENABLED)
                        .last("LIMIT 1"))
                .stream().findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND, "文件不存在"));
        if (!StringUtils.hasText(asset.getObjectKey())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "文件尚未迁移至对象存储");
        }
        return objectStorageGateway.createPresignedGet(asset.getObjectKey(), DOWNLOAD_TTL);
    }

    private void validateImageMetadata(
            final String fileName,
            final Long fileSize,
            final String contentType,
            final String bizType) {
        if (!StringUtils.hasText(fileName) || fileSize == null || fileSize <= 0 || fileSize > MAX_IMAGE_SIZE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "图片大小不合法");
        }
        if (!StringUtils.hasText(bizType) || !ALLOWED_BIZ_TYPES.contains(bizType.trim())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "图片业务类型不合法");
        }
        final String extension = normalizeExtension(fileName, contentType);
        if (!ALLOWED_IMAGE_TYPES.contains(extension)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "仅支持 JPG、PNG、WEBP 图片");
        }
        final String normalizedType = StringUtils.hasText(contentType) ? contentType.trim().toLowerCase(Locale.ROOT) : "";
        final boolean matches = switch (extension) {
            case "jpg" -> "image/jpeg".equals(normalizedType);
            case "png" -> "image/png".equals(normalizedType);
            case "webp" -> "image/webp".equals(normalizedType);
            default -> false;
        };
        if (!matches) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "图片扩展名与内容类型不一致");
        }
    }

    private UserFileUploadTicketDTO createUploadTicket(final SysFileAsset asset) {
        final ObjectStorageGateway.UploadTicket ticket = objectStorageGateway.createPresignedPost(
                asset.getObjectKey(), asset.getContentType(), MAX_IMAGE_SIZE, UPLOAD_TTL);
        final UserFileUploadTicketDTO result = new UserFileUploadTicketDTO();
        result.setFileNo(asset.getFileNo());
        result.setUploadUrl(ticket.uploadUrl());
        result.setFormData(ticket.formData());
        result.setExpiresAt(asset.getUploadExpiresAt());
        return result;
    }

    private String normalizeExtension(final String fileName, final String contentType) {
        String extension = "";
        if (StringUtils.hasText(fileName)) {
            final String safeName = Paths.get(fileName).getFileName().toString();
            final int dotIndex = safeName.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < safeName.length() - 1) {
                extension = safeName.substring(dotIndex + 1);
            }
        }
        if (!StringUtils.hasText(extension) && StringUtils.hasText(contentType)) {
            extension = switch (contentType.toLowerCase(Locale.ROOT)) {
                case "image/jpeg" -> "jpg";
                case "image/png" -> "png";
                case "image/webp" -> "webp";
                default -> "";
            };
        }
        extension = extension.toLowerCase(Locale.ROOT);
        return "jpeg".equals(extension) ? "jpg" : extension;
    }

    private UserFileAssetDTO toDTO(final SysFileAsset asset) {
        final UserFileAssetDTO dto = new UserFileAssetDTO();
        dto.setFileAssetId(asset.getId());
        dto.setFileNo(asset.getFileNo());
        dto.setFileName(asset.getFileName());
        dto.setFileUrl(asset.getFileUrl());
        dto.setFileSize(asset.getFileSize());
        dto.setFileType(asset.getFileType());
        return dto;
    }
}
