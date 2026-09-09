package com.mall.api.operation.command;

import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.station.vo.StationExceptionSubmitVO;

public interface OperationExceptionCommand {

    ExceptionRecordDTO reportStationException(StationExceptionSubmitVO command);
}
