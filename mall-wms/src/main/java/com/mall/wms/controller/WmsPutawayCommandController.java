package com.mall.wms.controller;

import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.result.Result;
import com.mall.wms.service.WmsInboundService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 与上线契约一致的上架命令资源，内部仍由入库领域服务执行。 */
@Validated
@RestController
@RequestMapping("/api/wms/putaways")
public class WmsPutawayCommandController {
    private final WmsInboundService inboundService;

    public WmsPutawayCommandController(final WmsInboundService inboundService) {
        this.inboundService = inboundService;
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:putaway:confirm')")
    public Result<PutawayTaskDTO> confirm(@PathVariable final Long id,
            @Valid @RequestBody final WmsCommandVO command) {
        return Result.success(inboundService.confirmPutaway(id, command));
    }
}
