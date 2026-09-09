package com.mall.station.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class StationWriteCapabilityFilterTest {

    @Test
    void sandbox_rejectsFrozenPickupCommandWithExplicitBusinessError() throws Exception {
        final MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.profiles.active", "sandbox")
                .withProperty("mall.station.write.pickup-enabled", "false");
        final StationWriteCapabilityFilter filter = new StationWriteCapabilityFilter(environment);
        final MockHttpServletRequest request = new MockHttpServletRequest(
                "POST", "/api/station/orders/1/items/2/pickup");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            throw new AssertionError("冻结的核销命令不应进入业务链");
        });

        assertEquals(503, response.getStatus());
        assertTrue(response.getContentAsString().contains("商品核销能力未开放"));
    }

    @Test
    void testProfile_doesNotFreezeComponentTests() throws Exception {
        final MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.profiles.active", "test");
        final StationWriteCapabilityFilter filter = new StationWriteCapabilityFilter(environment);
        final MockHttpServletRequest request = new MockHttpServletRequest(
                "POST", "/api/station/workbench/leaves");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final boolean[] invoked = {false};

        filter.doFilter(request, response, (req, res) -> invoked[0] = true);

        assertTrue(invoked[0]);
    }

    @Test
    void enabledCapabilityAllowsProtectedProfileCommand() throws Exception {
        final MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.profiles.active", "sandbox")
                .withProperty("mall.station.write.exception-enabled", "true");
        final StationWriteCapabilityFilter filter = new StationWriteCapabilityFilter(environment);
        final MockHttpServletRequest request = new MockHttpServletRequest(
                "POST", "/api/station/workbench/exceptions");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final boolean[] invoked = {false};

        filter.doFilter(request, response, (req, res) -> invoked[0] = true);

        assertTrue(invoked[0]);
    }
}
