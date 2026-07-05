package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.entity.SysFileAsset;
import com.mall.user.mapper.SysFileAssetMapper;
import com.mall.user.service.UserFileService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class UserFileServiceImpl extends UserReadSupport implements UserFileService {

    private static final long MAX_IMAGE_SIZE = 5L * 1024L * 1024L;
    private static final long ENABLED = 1L;
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_BIZ_TYPES = Set.of("USER_REVIEW_IMAGE", "USER_AFTERSALE_PROOF");
    private static final DateTimeFormatter DATE_PATH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter FILE_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SysFileAssetMapper fileAssetMapper;
    private final Path storageRoot;

    public UserFileServiceImpl(
            final SysFileAssetMapper fileAssetMapper,
            @Value("${mall.user.upload.root:uploads/user-h5}") final String storageRoot) {
        this.fileAssetMapper = fileAssetMapper;
        this.storageRoot = Paths.get(storageRoot).toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public UserFileAssetDTO uploadImage(
            final MultipartFile file,
            final Long userId,
            final String bizType,
            final String bizNo) {
        validateUpload(file, userId, bizType);
        final LocalDateTime now = LocalDateTime.now();
        final String originalName = StringUtils.hasText(file.getOriginalFilename())
                ? Paths.get(file.getOriginalFilename()).getFileName().toString()
                : "image";
        final String extension = normalizeExtension(originalName, file.getContentType());
        final String fileNo = "UF" + now.format(FILE_NO_FORMATTER) + IdWorker.getId();
        final Path dateDir = storageRoot.resolve(now.format(DATE_PATH_FORMATTER)).normalize();
        final Path target = dateDir.resolve(fileNo + "." + extension).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "文件路径不合法");
        }
        try {
            Files.createDirectories(dateDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "图片保存失败");
        }

        final SysFileAsset asset = new SysFileAsset();
        prepareCreate(asset, IdWorker.getId(), now);
        asset.setFileNo(fileNo);
        asset.setBizType(bizType.trim());
        asset.setBizNo(StringUtils.hasText(bizNo) ? bizNo.trim() : String.valueOf(userId));
        asset.setFileName(originalName);
        asset.setFileUrl("/api/user/files/" + fileNo);
        asset.setFileSize(file.getSize());
        asset.setFileType(extension);
        asset.setUploaderAccountId(userId);
        asset.setStatus(ENABLED);
        fileAssetMapper.insert(asset);
        return toDTO(asset);
    }

    @Override
    public Path resolveActiveFile(final String fileNo) {
        if (!StringUtils.hasText(fileNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "文件编号不能为空");
        }
        final SysFileAsset asset = fileAssetMapper.selectList(new LambdaQueryWrapper<SysFileAsset>()
                        .eq(SysFileAsset::getFileNo, fileNo.trim())
                        .eq(SysFileAsset::getStatus, ENABLED)
                        .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND, "文件不存在"));
        final Path matched = findFile(fileNo.trim(), asset.getFileType());
        if (matched == null || !Files.exists(matched)) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "文件不存在");
        }
        return matched;
    }

    private void validateUpload(final MultipartFile file, final Long userId, final String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "请选择要上传的图片");
        }
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        if (!StringUtils.hasText(bizType) || !ALLOWED_BIZ_TYPES.contains(bizType.trim())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "图片业务类型不合法");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单张图片不能超过5MB");
        }
        final String extension = normalizeExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_IMAGE_TYPES.contains(extension)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "仅支持 JPG、PNG、WEBP 图片");
        }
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

    private Path findFile(final String fileNo, final String fileType) {
        final String normalizedFileType = StringUtils.hasText(fileType) ? fileType.toLowerCase(Locale.ROOT) : "";
        try (var paths = Files.walk(storageRoot, 2)) {
            final String expected = fileNo + "." + normalizedFileType;
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> expected.equals(path.getFileName().toString()))
                    .findFirst()
                    .orElse(null);
        } catch (IOException exception) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "图片读取失败");
        }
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
