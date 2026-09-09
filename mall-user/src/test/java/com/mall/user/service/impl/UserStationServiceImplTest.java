package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.user.dto.UserStationDTO;
import com.mall.api.user.vo.UserStationQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.UsrStation;
import com.mall.user.mapper.UsrStationMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

@ExtendWith(MockitoExtension.class)
class UserStationServiceImplTest {

    @Mock
    private UsrStationMapper stationMapper;

    @Mock
    private UserConvert userConvert;

    @InjectMocks
    private UserStationServiceImpl userStationService;

    @Test
    void pageStations_success() {
        final UserStationQueryVO query = new UserStationQueryVO();
        query.setKeyword("海珠");
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setStationName("海珠测试自提点");
        final UserStationDTO stationDTO = new UserStationDTO();
        stationDTO.setId(720001L);
        stationDTO.setStationName("海珠测试自提点");
        final Page<UsrStation> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(station));
        when(stationMapper.selectPage(any(), any())).thenReturn(page);
        when(userConvert.toStationDTO(station)).thenReturn(stationDTO);

        final PageResult<UserStationDTO> result = userStationService.pageStations(query);

        assertEquals(1L, result.getTotal());
        assertEquals("海珠测试自提点", result.getList().get(0).getStationName());
    }

    @Test
    void pageStations_withPeriodExcludesUnavailableStations() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"),
                UsrStation.class);
        final UserStationQueryVO query = new UserStationQueryVO();
        query.setPeriodId(750001L);
        final Page<UsrStation> page = Page.of(1L, 20L);
        page.setTotal(0L);
        page.setRecords(List.of());
        when(stationMapper.selectPage(any(), any())).thenReturn(page);

        userStationService.pageStations(query);

        @SuppressWarnings("rawtypes")
        final ArgumentCaptor<Wrapper> wrapper = ArgumentCaptor.forClass(Wrapper.class);
        verify(stationMapper).selectPage(any(), wrapper.capture());
        assertTrue(wrapper.getValue().getCustomSqlSegment().contains("usr_station_period_availability"));
        assertTrue(((AbstractWrapper<?, ?, ?>) wrapper.getValue())
                .getParamNameValuePairs().containsValue(750001L));
    }

    @Test
    void getStation_nullId_throwParamError() {
        assertThrows(BusinessException.class, () -> userStationService.getStation(null));
    }

    @Test
    void getStation_closedStationIsNotExposedToClient() {
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setStatus(2L);
        when(stationMapper.selectById(720001L)).thenReturn(station);

        assertThrows(BusinessException.class, () -> userStationService.getStation(720001L));
    }

}
