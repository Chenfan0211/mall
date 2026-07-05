package com.mall.user.service;

import com.mall.api.user.dto.UserFileAssetDTO;
import java.nio.file.Path;
import org.springframework.web.multipart.MultipartFile;

public interface UserFileService {

    UserFileAssetDTO uploadImage(MultipartFile file, Long userId, String bizType, String bizNo);

    Path resolveActiveFile(String fileNo);
}
