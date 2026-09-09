package com.mall.station.service;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentUser;
import com.mall.common.security.DataScopeContext;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class StationLeaveSubjectResolver {

    public StationLeaveSubject resolve() {
        CurrentUser.requireId();
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (scope == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前账号没有自提点数据范围");
        }
        return new StationLeaveSubject(requireOnlyOne(scope.getStationIds(), "自提点"),
                requireOnlyOne(scope.getLeaderIds(), "团长"));
    }

    private Long requireOnlyOne(final Set<Long> ids, final String name) {
        if (ids == null || ids.size() != 1) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前账号" + name + "数据范围不唯一或为空");
        }
        return ids.iterator().next();
    }
}
