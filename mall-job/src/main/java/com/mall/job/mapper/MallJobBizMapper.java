package com.mall.job.mapper;

import com.mall.job.dto.JobEventSource;
import java.util.List;

public interface MallJobBizMapper {

    List<JobEventSource> selectTimeoutOrderEventSources();

    List<JobEventSource> selectPendingPaymentEventSources();

    List<JobEventSource> selectInventoryLockCompensationSources();

    List<JobEventSource> selectDuePeriodEventSources();

    int createPayReminderMessages();

    int retryFailedMessages();

    int refreshReportSnapshots();

    int markOverdueTodos();

    int createQualificationExpiryTodos();

    int createContractExpiryTodos();

    int detectLowInventory();

    int syncSearchSuggestWords();
}
