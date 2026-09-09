package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.user.entity.UsrUser;
import com.mall.user.mapper.UsrUserMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private UsrUserMapper userMapper;

    @InjectMocks
    private AdminUserServiceImpl service;

    @Test
    void pageUsers_successAndMasksMobile() {
        final UsrUser row = new UsrUser();
        row.setId(1L);
        row.setUserNo("USER-001");
        row.setNickname("Test User");
        row.setMobile("13800138000");
        final Page<UsrUser> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(userMapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.pageUsers(1, 20, "USER", 100L, 200L, 1L, 1L);

        assertEquals(1L, result.getTotal());
        assertEquals("USER-001", result.getList().get(0).userNo());
        assertEquals("138****8000", result.getList().get(0).mobile());
    }

    @Test
    void pageUsers_empty() {
        when(userMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));

        assertEquals(0, service.pageUsers(1, 20, null, null, null, null, null).getList().size());
    }
}
