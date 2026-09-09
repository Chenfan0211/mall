package com.mall.station.security;

import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Enforces the complete role-workbench trust boundary at method level. */
@Component("stationAuthorization")
public class StationAuthorization {

    private static final String PORTAL = "role-workbench-h5";
    private static final Long STATION_SUBJECT = 4L;
    private static final Long LEADER_SUBJECT = 5L;

    public boolean can(final String authority) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof MallLoginUser user)
                || !PORTAL.equals(user.getPortalCode())
                || !StringUtils.hasText(authority)
                || authentication.getAuthorities().stream().noneMatch(item -> authority.equals(item.getAuthority()))) {
            return false;
        }
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (scope == null || scope.isAllPlatform()) {
            return false;
        }
        if (Objects.equals(STATION_SUBJECT, user.getSubjectType())) {
            return user.getSubjectId() != null && scope.getStationIds().contains(user.getSubjectId());
        }
        if (Objects.equals(LEADER_SUBJECT, user.getSubjectType())) {
            return user.getSubjectId() != null
                    && scope.getLeaderIds().contains(user.getSubjectId())
                    && !scope.getStationIds().isEmpty();
        }
        return false;
    }
}
