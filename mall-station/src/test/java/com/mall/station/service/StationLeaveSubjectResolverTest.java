package com.mall.station.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mall.common.exception.BusinessException;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class StationLeaveSubjectResolverTest {

    private final StationLeaveSubjectResolver resolver = new StationLeaveSubjectResolver();

    @AfterEach
    void clearContext() {
        DataScopeContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolve_usesAuthenticatedSubjectAndSingleScopeBinding() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(900001L, "station", "station", 2L, 730001L), null, List.of()));
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setStationIds(Set.of(720001L));
        scope.setLeaderIds(Set.of(730001L));
        DataScopeContext.set(scope);

        final StationLeaveSubject subject = resolver.resolve();

        assertEquals(720001L, subject.stationId());
        assertEquals(730001L, subject.leaderId());
    }

    @Test
    void resolve_multipleStationScope_rejectsRequest() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(900001L, "station", "station", 2L, 730001L), null, List.of()));
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setStationIds(Set.of(720001L, 720002L));
        scope.setLeaderIds(Set.of(730001L));
        DataScopeContext.set(scope);

        assertThrows(BusinessException.class, resolver::resolve);
    }
}
