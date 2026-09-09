package com.mall.user.controller;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.api.user.dto.UserFileUploadTicketDTO;
import com.mall.api.user.vo.UserFileCompleteVO;
import com.mall.api.user.vo.UserFilePresignVO;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.user.service.UserFileService;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/user/files")
public class UserFileController {

    private final UserFileService userFileService;

    public UserFileController(final UserFileService userFileService) {
        this.userFileService = userFileService;
    }

    @PostMapping("/images/presign")
    @PreAuthorize("hasAuthority('user:file:upload')")
    public Result<UserFileUploadTicketDTO> createImageUpload(@jakarta.validation.Valid @RequestBody final UserFilePresignVO request) {
        return Result.success(userFileService.createImageUpload(request, CurrentUser.requireId()));
    }

    @PostMapping("/{fileNo}/complete")
    @PreAuthorize("hasAuthority('user:file:upload')")
    public Result<UserFileAssetDTO> completeImageUpload(
            @PathVariable final String fileNo,
            @jakarta.validation.Valid @RequestBody final UserFileCompleteVO request) {
        return Result.success(userFileService.completeImageUpload(fileNo, request.getIdempotentKey(), CurrentUser.requireId()));
    }

    @GetMapping("/{fileNo}")
    @PreAuthorize("hasAuthority('user:file:read')")
    public ResponseEntity<Void> getFile(@PathVariable final String fileNo) {
        final String url = userFileService.createDownloadUrl(fileNo, CurrentUser.requireId());
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }
}
