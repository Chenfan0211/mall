package com.mall.wms.controller;

import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.result.Result;
import com.mall.wms.service.WmsInboundService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

/** Command aliases following the public API contract (plural resource name). */
@Validated
@RestController
@RequestMapping("/api/wms/inbounds")
public class WmsInboundCommandController {

    private final WmsInboundService inboundService;

    public WmsInboundCommandController(final WmsInboundService inboundService) {
        this.inboundService = inboundService;
    }

    @PostMapping("/putaway-tasks/{id}/confirm")
    @PreAuthorize("hasAuthority('wms:putaway:confirm')")
    public Result<PutawayTaskDTO> confirmPutaway(@PathVariable final Long id,
            @Valid @RequestBody final WmsCommandVO command) {
        return Result.success(inboundService.confirmPutaway(id, command));
    }
}
