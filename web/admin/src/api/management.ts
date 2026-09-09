import { request } from '@/utils/request';
import type { PageResult } from '@/api/dashboard';

type QueryValue = string | number | undefined | null;

function buildSearch(query: Record<string, QueryValue>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') search.set(key, String(value));
    });
    return search.toString();
}

function page<T>(path: string, query: Record<string, QueryValue>) {
    const search = buildSearch(query);
    return request<PageResult<T>>(`${path}${search ? `?${search}` : ''}`);
}

export interface JobTaskDTO {
    id: number;
    taskNo: string;
    taskCode: string;
    taskName: string;
    bizType?: string;
    bizNo?: string;
    retryCount: number;
    nextRetryTime?: string;
    status: number;
    failReason?: string;
    createTime?: string;
    updateTime?: string;
}

export interface SystemConfigDTO {
    id: number;
    configCode: string;
    configName: string;
    configValue: string;
    configScopeType: number;
    configScopeId?: number;
    versionNo: number;
    status: number;
    createTime?: string;
    updateTime?: string;
}

export interface SystemOperationLogDTO {
    id: number;
    logNo: string;
    accountId: number;
    roleId?: number;
    portalCode: string;
    moduleCode: string;
    actionCode: string;
    actionName: string;
    bizType?: string;
    bizNo?: string;
    reason?: string;
    resultStatus: number;
    failReason?: string;
    ip?: string;
    createTime?: string;
}

export interface AdminUserDTO {
    id: number;
    userNo: string;
    nickname?: string;
    avatarUrl?: string;
    mobile?: string;
    defaultCityId?: number;
    defaultStationId?: number;
    riskLevel: number;
    status: number;
    memberLevel?: number;
    createTime?: string;
}

export interface ActivityDTO {
    id: number;
    activityNo: string;
    activityCode: string;
    activityName: string;
    activityType: number;
    positionCode?: string;
    coverAssetId?: number;
    startTime?: string;
    endTime?: string;
    description?: string;
    status: number;
    createTime?: string;
    updateTime?: string;
}

export interface MessageRecordDTO {
    id: number;
    msgNo: string;
    templateCode?: string;
    receiverType: number;
    receiverId?: number;
    channelType: number;
    title: string;
    content?: string;
    bizType?: string;
    bizNo?: string;
    readStatus: number;
    sendStatus: number;
    failReason?: string;
    createTime?: string;
}

export interface UserCommentDTO {
    id: number;
    commentNo: string;
    userId: number;
    productId: number;
    skuId?: number;
    stationId?: number;
    score: number;
    content: string;
    status: number;
    createTime?: string;
}

export interface LeaderApplicationDTO {
    id: number;
    applyNo: string;
    userId: number;
    cityId: number;
    stationId?: number;
    applyType: number;
    contactName: string;
    contactMobile: string;
    storeName?: string;
    storeAddress?: string;
    applyReason?: string;
    status: number;
    rejectReason?: string;
    auditTime?: string;
    createTime?: string;
}

export interface LeaderScoreDTO {
    leaderId: number;
    leaderNo: string;
    leaderName: string;
    stationId?: number;
    stationName?: string;
    cityId?: number;
    totalOrderCount: number;
    fulfilledOrderCount: number;
    afterSaleCount: number;
    exceptionCount: number;
    fulfillRate: number | null;
    score: number | null;
}

export interface RankTagDTO {
    id: number;
    tagCode: string;
    tagName: string;
    categoryId?: number;
    sortNo: number;
    status: number;
    createTime?: string;
    updateTime?: string;
}

export interface ReportSnapshotDTO {
    id: number;
    snapshotNo: string;
    reportType: number;
    statDate: string;
    cityId?: number;
    supplierId?: number;
    stationId?: number;
    warehouseId?: number;
    metricJson: string;
    status: number;
    createTime?: string;
}

export interface ReportExportTaskDTO {
    id: number;
    exportTaskNo: string;
    reportType: number;
    accountId: number;
    filterJson?: string;
    fileAssetId?: number;
    status: number;
    failReason?: string;
    createTime?: string;
}

export function pageJobTasks(query: Record<string, QueryValue>) {
    return page<JobTaskDTO>('/job/tasks', query);
}

export function pageSystemConfigs(query: Record<string, QueryValue>) {
    return page<SystemConfigDTO>('/system/configs', query);
}

export function pageSystemOperationLogs(query: Record<string, QueryValue>) {
    return page<SystemOperationLogDTO>('/system/operation-logs', query);
}

export function pageAdminUsers(query: Record<string, QueryValue>) {
    return page<AdminUserDTO>('/user/admin/users', query);
}

export function pageActivities(query: Record<string, QueryValue>) {
    return page<ActivityDTO>('/content/activities', query);
}

export function pageMessages(query: Record<string, QueryValue>) {
    return page<MessageRecordDTO>('/notify/messages', query);
}

export function pageUserComments(query: Record<string, QueryValue>) {
    return page<UserCommentDTO>('/user/products/comments', query);
}

export function pageLeaderApplications(query: Record<string, QueryValue>) {
    return page<LeaderApplicationDTO>('/station/base/leader-applications', query);
}

export function pageLeaderScores(query: Record<string, QueryValue>) {
    return page<LeaderScoreDTO>('/station/workbench/leader-scores', query);
}

export function pageRankTags(query: Record<string, QueryValue>) {
    return page<RankTagDTO>('/product/rank-tags', query);
}

export function pageReportSnapshots(query: Record<string, QueryValue>, path = '/report/snapshots') {
    return page<ReportSnapshotDTO>(path, query);
}

export function pageReportExportTasks(query: Record<string, QueryValue>) {
    return page<ReportExportTaskDTO>('/report/export-tasks', query);
}
