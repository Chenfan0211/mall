package com.mall.job.service.impl;

import com.mall.job.mapper.MallJobBizMapper;
import com.mall.job.dto.JobEventSource;
import com.mall.job.service.MallScheduledJobService;
import com.mall.job.service.PaymentQueryGateway;
import com.mall.job.service.PaymentRefundRetryGateway;
import com.mall.job.service.SplitRetryGateway;
import com.mall.job.service.DomainJobCommandGateway;
import com.mall.job.service.SystemTaskExecutionService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MallScheduledJobServiceImpl implements MallScheduledJobService {

    private static final DateTimeFormatter MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final MallJobBizMapper jobBizMapper;
    private final SystemTaskExecutionService systemTaskExecutionService;
    private final Clock clock;
    private final PaymentQueryGateway paymentQueryGateway;
    private final PaymentRefundRetryGateway paymentRefundRetryGateway;
    private final SplitRetryGateway splitRetryGateway;
    private final DomainJobCommandGateway domainJobCommandGateway;

    @org.springframework.beans.factory.annotation.Autowired
    public MallScheduledJobServiceImpl(
            final MallJobBizMapper jobBizMapper,
            final SystemTaskExecutionService systemTaskExecutionService,
            final Clock clock,
            final PaymentQueryGateway paymentQueryGateway,
            final PaymentRefundRetryGateway paymentRefundRetryGateway,
            final SplitRetryGateway splitRetryGateway,
            final DomainJobCommandGateway domainJobCommandGateway) {
        this.jobBizMapper = jobBizMapper;
        this.systemTaskExecutionService = systemTaskExecutionService;
        this.clock = clock;
        this.paymentQueryGateway = paymentQueryGateway;
        this.paymentRefundRetryGateway = paymentRefundRetryGateway;
        this.splitRetryGateway = splitRetryGateway;
        this.domainJobCommandGateway = domainJobCommandGateway;
    }

    @Override
    public long closeTimeoutOrders() {
        return systemTaskExecutionService.execute(
                "ORDER_CLOSE_TIMEOUT",
                "未支付订单超时关闭",
                "order",
                "ALL",
                minuteKey("ORDER_CLOSE_TIMEOUT"),
                this::closeTimeoutOrdersAndPublish);
    }

    @Override
    public long createPayReminderMessages() {
        return systemTaskExecutionService.execute(
                "PAY_REMIND_LAST_FIVE_MINUTES",
                "支付最后5分钟提醒",
                "message",
                "ALL",
                minuteKey("PAY_REMIND_LAST_FIVE_MINUTES"),
                jobBizMapper::createPayReminderMessages);
    }

    @Override
    public long closeDuePublishedPeriods() {
        return systemTaskExecutionService.execute(
                "SALE_PERIOD_CUTOFF",
                "团期截团处理",
                "sale_period",
                "ALL",
                minuteKey("SALE_PERIOD_CUTOFF"),
                this::closeDuePeriodsAndPublish);
    }

    @Override
    public long retryFailedMessages() {
        return systemTaskExecutionService.execute(
                "MESSAGE_SEND_RETRY",
                "消息发送失败重试",
                "message",
                "ALL",
                minuteKey("MESSAGE_SEND_RETRY"),
                jobBizMapper::retryFailedMessages);
    }

    @Override
    public long retryFailedRefunds() {
        return systemTaskExecutionService.execute(
                "REFUND_RETRY",
                "退款失败重试",
                "refund",
                "ALL",
                minuteKey("REFUND_RETRY"),
                () -> paymentRefundRetryGateway.retryFailedRefunds("JOB-REFUND-RETRY-" + minuteKey("REFUND_RETRY")));
    }

    @Override
    public long retryFailedSplits() {
        return systemTaskExecutionService.execute(
                "SPLIT_RETRY",
                "分账失败重试",
                "split",
                "ALL",
                minuteKey("SPLIT_RETRY"),
                () -> splitRetryGateway.retryFailedSplits("JOB-SPLIT-RETRY-" + minuteKey("SPLIT_RETRY")));
    }

    @Override
    public long createReconciliationBatches() {
        return systemTaskExecutionService.execute(
                "RECONCILIATION_BATCH_CREATE",
                "资金对账批次生成",
                "finance",
                "ALL",
                dateKey("RECONCILIATION_BATCH_CREATE"),
                () -> domainJobCommandGateway.createReconciliationBatch(dateKey("RECONCILIATION_BATCH_CREATE")));
    }

    @Override
    public long refreshReportSnapshots() {
        return systemTaskExecutionService.execute(
                "REPORT_SNAPSHOT_REFRESH",
                "报表与驾驶舱快照刷新",
                "report",
                "ALL",
                dateKey("REPORT_SNAPSHOT_REFRESH"),
                jobBizMapper::refreshReportSnapshots);
    }

    @Override
    public long markOverdueTodos() {
        return systemTaskExecutionService.execute(
                "TODO_SLA_OVERDUE",
                "待办SLA超时升级",
                "todo",
                "ALL",
                minuteKey("TODO_SLA_OVERDUE"),
                jobBizMapper::markOverdueTodos);
    }

    @Override
    public long createSupplierExpiryTodos() {
        return systemTaskExecutionService.execute(
                "SUPPLIER_EXPIRY_TODO",
                "供应商资质合同到期提醒",
                "supplier",
                "ALL",
                dateKey("SUPPLIER_EXPIRY_TODO"),
                () -> jobBizMapper.createQualificationExpiryTodos() + jobBizMapper.createContractExpiryTodos());
    }

    @Override
    public long detectLowInventory() {
        return systemTaskExecutionService.execute(
                "LOW_INVENTORY_CHECK",
                "低库存补货检测",
                "inventory",
                "ALL",
                minuteKey("LOW_INVENTORY_CHECK"),
                jobBizMapper::detectLowInventory);
    }

    @Override
    public long syncSearchSuggestWords() {
        return systemTaskExecutionService.execute(
                "SEARCH_SUGGEST_SYNC",
                "搜索联想词同步补偿",
                "search",
                "ALL",
                minuteKey("SEARCH_SUGGEST_SYNC"),
                jobBizMapper::syncSearchSuggestWords);
    }

    private String minuteKey(final String taskCode) {
        return taskCode + ":" + MINUTE_FORMATTER.format(LocalDateTime.now(clock));
    }

    @Override
    public long reconcilePendingPayments() {
        return systemTaskExecutionService.execute(
                "PAYMENT_QUERY_RECONCILE", "支付查单补偿", "payment", "ALL",
                minuteKey("PAYMENT_QUERY_RECONCILE"), this::reconcilePendingPaymentsAndCount);
    }

    @Override
    public long reconcileInventoryLockCompensations() {
        return systemTaskExecutionService.execute(
                "INVENTORY_LOCK_COMPENSATION", "库存锁释放异常补偿", "inventory", "ALL",
                minuteKey("INVENTORY_LOCK_COMPENSATION"), this::reconcileInventoryLockCompensationsAndCount);
    }

    private int closeTimeoutOrdersAndPublish() {
        final List<JobEventSource> sources = jobBizMapper.selectTimeoutOrderEventSources();
        // Trade 在同一事务内关闭订单并写库存释放、支付超时 Outbox；Job 只负责扫描和调用领域命令。
        int affected = 0;
        for (final JobEventSource source : sources) {
            affected += domainJobCommandGateway.closeTimeoutOrder(source.getBizNo(),
                    "JOB-ORDER_PAY_TIMEOUT-" + source.getBizNo());
        }
        return affected;
    }

    private int reconcileInventoryLockCompensationsAndCount() {
        final List<JobEventSource> sources = jobBizMapper.selectInventoryLockCompensationSources();
        for (final JobEventSource source : sources) {
            final long status = source.getInventoryLockStatus() == null ? 50L : source.getInventoryLockStatus();
            final long nextAttempt = (source.getInventoryLockRetryCount() == null
                    ? 0L : source.getInventoryLockRetryCount()) + 1L;
            if (status == 60L) {
                domainJobCommandGateway.retryInventorySaleConfirmation(source.getBizNo(),
                        "JOB-INVENTORY-SALE-" + source.getBizNo() + "-R" + nextAttempt);
            } else if (status == 50L || status == 70L) {
                domainJobCommandGateway.retryInventoryRelease(source.getBizNo(),
                        "JOB-INVENTORY-RELEASE-" + source.getBizNo() + "-R" + nextAttempt);
            } else {
                throw new IllegalStateException("未知库存 Saga 补偿状态: " + status);
            }
        }
        return sources.size();
    }

    private int reconcilePendingPaymentsAndCount() {
        final List<JobEventSource> sources = jobBizMapper.selectPendingPaymentEventSources();
        for (final JobEventSource source : sources) {
            paymentQueryGateway.reconcile(source.getPayNo(), "JOB-PAYMENT-QUERY-" + source.getPayNo());
        }
        return sources.size();
    }

    private int closeDuePeriodsAndPublish() {
        final List<JobEventSource> sources = jobBizMapper.selectDuePeriodEventSources();
        int affected = 0;
        for (final JobEventSource source : sources) {
            final String key = "JOB-SALE_PERIOD_CUTOFF-" + source.getBizNo();
            affected += domainJobCommandGateway.closePeriod(source.getBizNo(), key);
        }
        return affected;
    }

    private String dateKey(final String taskCode) {
        return taskCode + ":" + DATE_FORMATTER.format(LocalDate.now(clock));
    }
}
