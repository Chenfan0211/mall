package com.mall.wms.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mall.api.wms.vo.WmsCommandVO;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class WmsControllerMappingContractTest {

    @Test
    void publicWriteRoutes_areUnique() {
        final List<Class<?>> controllers = List.of(
                WmsInboundController.class,
                WmsInboundCommandController.class,
                WmsPutawayCommandController.class,
                WmsCommandAliasController.class,
                WmsOutboundController.class);

        final List<String> routes = controllers.stream()
                .flatMap(controller -> Arrays.stream(controller.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(PostMapping.class))
                        .flatMap(method -> routes(controller, method).stream()))
                .toList();

        assertEquals(routes.stream().distinct().count(), routes.size(),
                "WMS 写接口存在重复 Spring MVC 映射: " + routes);
    }

    @Test
    void publicWriteRoutes_requireExplicitButtonAuthority() {
        final List<Class<?>> controllers = List.of(
                WmsInboundController.class,
                WmsInboundCommandController.class,
                WmsPutawayCommandController.class,
                WmsCommandAliasController.class,
                WmsOutboundController.class);

        controllers.stream()
                .flatMap(controller -> Arrays.stream(controller.getDeclaredMethods()))
                .filter(method -> method.isAnnotationPresent(PostMapping.class))
                .forEach(method -> {
                    final PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
                    assertFalse(authorization == null || authorization.value().contains("isPortal('warehouse-h5')"),
                            method + " 不得用 warehouse-h5 端标识绕过按钮权限");
                });
    }

    @Test
    void publicCommand_doesNotExposeClientAccountId() {
        assertFalse(Arrays.stream(WmsCommandVO.class.getDeclaredFields())
                        .map(Field::getName)
                        .anyMatch("accountId"::equals),
                "WMS 公开写命令不得接收客户端 accountId");
    }

    private List<String> routes(final Class<?> controller, final Method method) {
        final RequestMapping requestMapping = controller.getAnnotation(RequestMapping.class);
        final String[] prefixes = requestMapping == null || requestMapping.value().length == 0
                ? new String[] {""}
                : requestMapping.value();
        final String[] paths = method.getAnnotation(PostMapping.class).value();
        return Arrays.stream(prefixes)
                .flatMap(prefix -> Arrays.stream(paths).map(path -> prefix + path))
                .toList();
    }
}
