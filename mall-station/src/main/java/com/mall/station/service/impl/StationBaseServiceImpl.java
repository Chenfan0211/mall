package com.mall.station.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.station.dto.LeaderDTO;
import com.mall.api.station.dto.StationDTO;
import com.mall.api.station.dto.StationLeaderDTO;
import com.mall.api.station.dto.StationLeaveDTO;
import com.mall.api.station.vo.StationLeaveAuditVO;
import com.mall.api.station.vo.LeaderQueryVO;
import com.mall.api.station.vo.StationLeaveApplyVO;
import com.mall.api.station.vo.StationLeaveQueryVO;
import com.mall.api.station.vo.StationQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.audit.OperationAuditEventFactory;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.station.convert.StationConvert;
import com.mall.station.entity.UsrLeader;
import com.mall.station.entity.SalePublishPeriod;
import com.mall.station.entity.UsrStation;
import com.mall.station.entity.UsrStationLeader;
import com.mall.station.entity.UsrStationLeave;
import com.mall.station.mapper.UsrLeaderMapper;
import com.mall.station.mapper.SalePublishPeriodMapper;
import com.mall.station.mapper.UsrStationLeaderMapper;
import com.mall.station.mapper.UsrStationLeaveMapper;
import com.mall.station.mapper.UsrStationMapper;
import com.mall.station.mapper.UsrStationPeriodAvailabilityMapper;
import com.mall.station.service.StationBaseService;
import com.mall.station.service.StationLeaveSubject;
import com.mall.station.service.StationLeaveSubjectResolver;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class StationBaseServiceImpl extends StationReadSupport implements StationBaseService {

    private static final Long LEAVE_WAIT_AUDIT = 10L;
    private static final Long LEAVE_PASS = 20L;
    private static final Long LEAVE_REJECTED = 30L;
    private static final Long LEAVE_CANCELLED = 40L;
    private static final Long BIND_ACTIVE = 1L;
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final UsrStationMapper stationMapper;
    private final UsrLeaderMapper leaderMapper;
    private final UsrStationLeaderMapper stationLeaderMapper;
    private final UsrStationLeaveMapper stationLeaveMapper;
    private final StationConvert stationConvert;
    private final SalePublishPeriodMapper periodMapper;
    private final StationLeaveSubjectResolver leaveSubjectResolver;
    private final OutboxPublisher outboxPublisher;
    private final UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper;

    public StationBaseServiceImpl(
            final UsrStationMapper stationMapper,
            final UsrLeaderMapper leaderMapper,
            final UsrStationLeaderMapper stationLeaderMapper,
            final UsrStationLeaveMapper stationLeaveMapper,
            final StationConvert stationConvert,
            final SalePublishPeriodMapper periodMapper,
            final StationLeaveSubjectResolver leaveSubjectResolver,
            final OutboxPublisher outboxPublisher,
            final UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper) {
        this.stationMapper = stationMapper;
        this.leaderMapper = leaderMapper;
        this.stationLeaderMapper = stationLeaderMapper;
        this.stationLeaveMapper = stationLeaveMapper;
        this.stationConvert = stationConvert;
        this.periodMapper = periodMapper;
        this.leaveSubjectResolver = leaveSubjectResolver;
        this.outboxPublisher = outboxPublisher;
        this.stationPeriodAvailabilityMapper = stationPeriodAvailabilityMapper;
    }

    @Override
    public PageResult<StationDTO> pageStations(final StationQueryVO query) {
        final StationQueryVO safeQuery = query == null ? new StationQueryVO() : query;
        final LambdaQueryWrapper<UsrStation> wrapper = new LambdaQueryWrapper<UsrStation>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(UsrStation::getStationNo, safeQuery.getKeyword())
                        .or()
                        .like(UsrStation::getStationName, safeQuery.getKeyword())
                        .or()
                        .like(UsrStation::getContactName, safeQuery.getKeyword())
                        .or()
                        .like(UsrStation::getContactMobile, safeQuery.getKeyword()))
                .eq(safeQuery.getCityId() != null, UsrStation::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, UsrStation::getId, safeQuery.getStationId())
                .eq(safeQuery.getStatus() != null, UsrStation::getStatus, safeQuery.getStatus())
                .orderByDesc(UsrStation::getId);
        return toPage(safeQuery, stationMapper, wrapper, stationConvert::toStationDTO);
    }

    @Override
    public StationDTO getStation(final Long id) {
        return getById(id, stationMapper, stationConvert::toStationDTO, "自提点");
    }

    @Override
    public PageResult<LeaderDTO> pageLeaders(final LeaderQueryVO query) {
        final LeaderQueryVO safeQuery = query == null ? new LeaderQueryVO() : query;
        final java.util.List<Long> leaderIds = listLeaderIdsByStation(safeQuery.getStationId());
        final LambdaQueryWrapper<UsrLeader> wrapper = new LambdaQueryWrapper<UsrLeader>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(UsrLeader::getLeaderNo, safeQuery.getKeyword())
                        .or()
                        .like(UsrLeader::getLeaderName, safeQuery.getKeyword())
                        .or()
                        .like(UsrLeader::getLeaderMobile, safeQuery.getKeyword()))
                .eq(safeQuery.getLeaderId() != null, UsrLeader::getId, safeQuery.getLeaderId())
                .eq(safeQuery.getStatus() != null, UsrLeader::getStatus, safeQuery.getStatus())
                .in(!leaderIds.isEmpty(), UsrLeader::getId, leaderIds)
                .eq(safeQuery.getStationId() != null && leaderIds.isEmpty(), UsrLeader::getId, -1L)
                .orderByDesc(UsrLeader::getId);
        return toPage(safeQuery, leaderMapper, wrapper, stationConvert::toLeaderDTO);
    }

    @Override
    public LeaderDTO getLeader(final Long id) {
        return getById(id, leaderMapper, stationConvert::toLeaderDTO, "团长");
    }

    @Override
    public PageResult<StationLeaderDTO> pageStationLeaders(final LeaderQueryVO query) {
        final LeaderQueryVO safeQuery = query == null ? new LeaderQueryVO() : query;
        final LambdaQueryWrapper<UsrStationLeader> wrapper = new LambdaQueryWrapper<UsrStationLeader>()
                .eq(safeQuery.getStationId() != null, UsrStationLeader::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getLeaderId() != null, UsrStationLeader::getLeaderId, safeQuery.getLeaderId())
                .eq(safeQuery.getBindStatus() != null, UsrStationLeader::getBindStatus, safeQuery.getBindStatus())
                .orderByDesc(UsrStationLeader::getId);
        return toPage(safeQuery, stationLeaderMapper, wrapper, stationConvert::toStationLeaderDTO);
    }

    @Override
    public StationLeaderDTO getStationLeader(final Long id) {
        return getById(id, stationLeaderMapper, stationConvert::toStationLeaderDTO, "自提点团长绑定");
    }

    @Override
    public PageResult<StationLeaveDTO> pageLeaves(final StationLeaveQueryVO query) {
        final StationLeaveQueryVO safeQuery = query == null ? new StationLeaveQueryVO() : query;
        final LambdaQueryWrapper<UsrStationLeave> wrapper = new LambdaQueryWrapper<UsrStationLeave>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(UsrStationLeave::getLeaveNo, safeQuery.getKeyword())
                        .or()
                        .like(UsrStationLeave::getReason, safeQuery.getKeyword()))
                .eq(safeQuery.getCityId() != null, UsrStationLeave::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, UsrStationLeave::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getLeaderId() != null, UsrStationLeave::getLeaderId, safeQuery.getLeaderId())
                .eq(safeQuery.getAuditStatus() != null, UsrStationLeave::getAuditStatus,
                        safeQuery.getAuditStatus())
                .orderByDesc(UsrStationLeave::getId);
        return toPage(safeQuery, stationLeaveMapper, wrapper, stationConvert::toStationLeaveDTO);
    }

    @Override
    public StationLeaveDTO getLeave(final Long id) {
        return getById(id, stationLeaveMapper, stationConvert::toStationLeaveDTO, "休假申请");
    }

    @Override
    @Transactional
    public StationLeaveDTO applyLeave(final StationLeaveApplyVO request) {
        if (request == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假申请不能为空");
        }
        validateLeaveRequest(request);
        final StationLeaveSubject subject = leaveSubjectResolver.resolve();
        final UsrStation station = stationMapper.selectByIdForUpdate(subject.stationId());
        if (station == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "自提点不存在");
        }
        final UsrLeader leader = leaderMapper.selectById(subject.leaderId());
        if (leader == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团长不存在");
        }
        if (stationLeaderMapper.selectCount(new LambdaQueryWrapper<UsrStationLeader>()
                .eq(UsrStationLeader::getStationId, subject.stationId())
                .eq(UsrStationLeader::getLeaderId, subject.leaderId())
                .eq(UsrStationLeader::getBindStatus, BIND_ACTIVE)) != 1L) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前团长不属于自提点");
        }
        final SalePublishPeriod period = periodMapper.selectById(request.getPeriodId());
        if (period == null || !Objects.equals(station.getCityId(), period.getCityId())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期与自提点城市不一致");
        }
        final UsrStationLeave existing = stationLeaveMapper.selectOne(new LambdaQueryWrapper<UsrStationLeave>()
                .eq(UsrStationLeave::getStationId, subject.stationId())
                .eq(UsrStationLeave::getLeaderId, subject.leaderId())
                .eq(UsrStationLeave::getPeriodId, request.getPeriodId())
                .eq(UsrStationLeave::getIdempotentKey, request.getIdempotentKey()));
        if (existing != null) {
            if (!sameLeaveFingerprint(existing, request)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已用于其他休假申请");
            }
            return stationConvert.toStationLeaveDTO(existing);
        }
        validateNoLeaveOverlap(subject, request);
        final LocalDateTime now = LocalDateTime.now();
        final UsrStationLeave leave = new UsrStationLeave();
        prepareCreate(leave, IdWorker.getId(), now);
        leave.setLeaveNo(buildNo("LV", now));
        leave.setStationId(subject.stationId());
        leave.setLeaderId(subject.leaderId());
        leave.setPeriodId(request.getPeriodId());
        leave.setIdempotentKey(request.getIdempotentKey());
        leave.setStartTime(request.getStartTime());
        leave.setEndTime(request.getEndTime());
        leave.setReason(request.getReason());
        leave.setAuditStatus(LEAVE_WAIT_AUDIT);
        leave.setAuditAccountId(null);
        leave.setAuditTime(null);
        leave.setAuditRemark(null);
        leave.setCityId(station.getCityId());
        stationLeaveMapper.insert(leave);
        outboxPublisher.enqueue(OperationAuditEventFactory.success(
                "station:leave:apply", "STATION_LEAVE", leave.getLeaveNo(), "NONE", "WAIT_AUDIT",
                request.getIdempotentKey(), request.getReason()));
        return stationConvert.toStationLeaveDTO(leave);
    }

    @Override
    @Transactional
    public StationLeaveDTO cancelLeave(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假申请ID不能为空");
        }
        final UsrStationLeave leave = stationLeaveMapper.selectById(id);
        if (leave == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "休假申请不存在");
        }
        if (Objects.equals(leave.getAuditStatus(), LEAVE_CANCELLED)) {
            return stationConvert.toStationLeaveDTO(leave);
        }
        if (!Objects.equals(leave.getAuditStatus(), LEAVE_WAIT_AUDIT)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "只有待审核休假申请才能撤回");
        }
        final LocalDateTime now = LocalDateTime.now();
        leave.setAuditStatus(LEAVE_CANCELLED);
        leave.setAuditTime(now);
        leave.setAuditRemark("申请人撤回");
        prepareUpdate(leave, now);
        stationLeaveMapper.updateById(leave);
        return stationConvert.toStationLeaveDTO(leave);
    }

    private boolean sameLeaveFingerprint(final UsrStationLeave existing, final StationLeaveApplyVO request) {
        return Objects.equals(existing.getPeriodId(), request.getPeriodId())
                && Objects.equals(existing.getStartTime(), request.getStartTime())
                && Objects.equals(existing.getEndTime(), request.getEndTime())
                && Objects.equals(existing.getReason(), request.getReason());
    }

    @Override
    @Transactional
    public StationLeaveDTO auditLeave(final Long id, final StationLeaveAuditVO request) {
        if (id == null || request == null || request.getApproved() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假审核参数不完整");
        }
        final UsrStationLeave leave = stationLeaveMapper.selectByIdForUpdate(id);
        if (leave == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "休假申请不存在");
        }
        final Long targetStatus = Boolean.TRUE.equals(request.getApproved()) ? LEAVE_PASS : LEAVE_REJECTED;
        if (Objects.equals(leave.getAuditStatus(), targetStatus)) {
            return stationConvert.toStationLeaveDTO(leave);
        }
        if (!Objects.equals(leave.getAuditStatus(), LEAVE_WAIT_AUDIT)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前休假状态不能审核");
        }
        if (leave.getStationId() == null || leave.getPeriodId() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "历史休假申请缺少团期归属，不能审核");
        }
        if (stationMapper.selectByIdForUpdate(leave.getStationId()) == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "自提点不存在");
        }
        final LocalDateTime now = LocalDateTime.now();
        final String remark = StringUtils.hasText(request.getRemark())
                ? request.getRemark() : (Objects.equals(targetStatus, LEAVE_PASS) ? "审核通过" : "审核驳回");
        if (Objects.equals(targetStatus, LEAVE_PASS)
                && stationPeriodAvailabilityMapper.upsertUnavailable(leave.getStationId(), leave.getPeriodId(),
                        leave.getId(), leave.getReason(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点团期休假状态更新失败");
        }
        leave.setAuditStatus(targetStatus);
        leave.setAuditAccountId(com.mall.common.security.CurrentUser.requireAccountId());
        leave.setAuditTime(now);
        leave.setAuditRemark(remark);
        prepareUpdate(leave, now);
        if (stationLeaveMapper.updateById(leave) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "休假审核状态更新失败");
        }
        outboxPublisher.enqueue(OperationAuditEventFactory.success(
                "station:leader-audit:approve", "STATION_LEAVE", leave.getLeaveNo(), "WAIT_AUDIT",
                Objects.equals(targetStatus, LEAVE_PASS) ? "APPROVED" : "REJECTED",
                leave.getLeaveNo() + ":" + targetStatus, remark));
        return stationConvert.toStationLeaveDTO(leave);
    }

    private java.util.List<Long> listLeaderIdsByStation(final Long stationId) {
        if (stationId == null) {
            return java.util.List.of();
        }
        return stationLeaderMapper.selectList(new LambdaQueryWrapper<UsrStationLeader>()
                        .eq(UsrStationLeader::getStationId, stationId))
                .stream()
                .map(UsrStationLeader::getLeaderId)
                .toList();
    }

    private void validateLeaveRequest(final StationLeaveApplyVO request) {
        if (request.getPeriodId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "团期ID不能为空");
        }
        if (!StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "幂等键不能为空");
        }
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假开始和结束时间不能为空");
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假结束时间必须晚于开始时间");
        }
        if (!StringUtils.hasText(request.getReason())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "休假原因不能为空");
        }
    }

    private void validateNoLeaveOverlap(final StationLeaveSubject subject, final StationLeaveApplyVO request) {
        final LambdaQueryWrapper<UsrStationLeave> wrapper = new LambdaQueryWrapper<UsrStationLeave>()
                .eq(UsrStationLeave::getStationId, subject.stationId())
                .eq(UsrStationLeave::getLeaderId, subject.leaderId())
                .eq(UsrStationLeave::getPeriodId, request.getPeriodId())
                .in(UsrStationLeave::getAuditStatus, List.of(LEAVE_WAIT_AUDIT, LEAVE_PASS));
        if (stationLeaveMapper.selectCount(wrapper) > 0L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前时间段已有休假申请");
        }
    }

    private String buildNo(final String prefix, final LocalDateTime now) {
        return prefix + NO_TIME_FORMATTER.format(now) + IdWorker.getIdStr();
    }
}
