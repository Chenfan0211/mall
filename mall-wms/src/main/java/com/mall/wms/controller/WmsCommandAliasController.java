package com.mall.wms.controller;

import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.dto.ReturnHandoverDTO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.result.Result;
import com.mall.wms.service.WmsInboundService;
import com.mall.wms.service.WmsOutboundService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Public command routes kept independent from the legacy read-model prefixes. */
@Validated
@RestController
public class WmsCommandAliasController {

    private final WmsInboundService inboundService;
    private final WmsOutboundService outboundService;

    public WmsCommandAliasController(final WmsInboundService inboundService,
            final WmsOutboundService outboundService) {
        this.inboundService = inboundService;
        this.outboundService = outboundService;
    }

    @PostMapping("/api/wms/putaways/{id}/confirm")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:putaway:confirm')")
    public Result<PutawayTaskDTO> confirmPutaway(@PathVariable final Long id,
            @Valid @RequestBody final WmsCommandVO command) {
        return Result.success(inboundService.confirmPutaway(id, command));
    }

    @PostMapping("/api/wms/returns/{id}/handover")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:return:handover')")
    public Result<ReturnHandoverDTO> confirmReturn(@PathVariable final Long id,
            @Valid @RequestBody final WmsCommandVO command) {
        return Result.success(outboundService.confirmReturnHandover(id, command));
    }
}
