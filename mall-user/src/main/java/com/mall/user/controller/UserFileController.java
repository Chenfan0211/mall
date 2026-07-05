package com.mall.user.controller;

import com.mall.api.user.dto.UserFileAssetDTO;
import com.mall.common.result.Result;
import com.mall.user.service.UserFileService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/user/files")
public class UserFileController {

    private final UserFileService userFileService;

    public UserFileController(final UserFileService userFileService) {
        this.userFileService = userFileService;
    }

    @PostMapping("/images")
    public Result<UserFileAssetDTO> uploadImage(
            @RequestParam("file") final MultipartFile file,
            @RequestParam("userId") final Long userId,
            @RequestParam("bizType") final String bizType,
            @RequestParam(value = "bizNo", required = false) final String bizNo) {
        return Result.success(userFileService.uploadImage(file, userId, bizType, bizNo));
    }

    @GetMapping("/{fileNo}")
    public ResponseEntity<Resource> getFile(@PathVariable final String fileNo) throws IOException {
        final Path file = userFileService.resolveActiveFile(fileNo);
        final String contentType = Files.probeContentType(file);
        final MediaType mediaType = contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(new ByteArrayResource(Files.readAllBytes(file)));
    }
}
