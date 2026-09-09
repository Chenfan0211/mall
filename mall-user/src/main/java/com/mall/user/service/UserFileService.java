package com.mall.user.service;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.api.user.dto.UserFileUploadTicketDTO;
import com.mall.api.user.vo.UserFilePresignVO;

public interface UserFileService {

    UserFileUploadTicketDTO createImageUpload(UserFilePresignVO request, Long userId);

    UserFileAssetDTO completeImageUpload(String fileNo, String idempotentKey, Long userId);

    String createDownloadUrl(String fileNo, Long userId);

}
