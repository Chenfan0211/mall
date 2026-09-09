package com.mall.notify.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.notify.dto.MessageRecordDTO;
import com.mall.notify.service.MessageRecordService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/notify/messages")
public class MessageRecordController {
    private final MessageRecordService service;

    public MessageRecordController(final MessageRecordService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notify:message:view')")
    public Result<PageResult<MessageRecordDTO>> page(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long channelType,
            @RequestParam(required = false) final Long sendStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate endDate) {
        return Result.success(service.page(pageNum, pageSize, keyword, channelType, sendStatus, startDate, endDate));
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("hasAuthority('notify:message:read')")
    public Result<Boolean> markRead(@PathVariable final Long id) {
        return Result.success(service.markRead(id));
    }
}
