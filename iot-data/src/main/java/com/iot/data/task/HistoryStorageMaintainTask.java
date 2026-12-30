package com.iot.data.task;

import com.iot.data.service.HistoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * Scheduled maintenance for history storage.
 *
 * <p>Delegates to the active {@link HistoryStore}. For the MySQL backend this
 * drops monthly partitions older than the configured retention window. Partition
 * creation itself is handled lazily at write time, so this task only enforces
 * retention.</p>
 *
 * @author iot
 */
@Component
public class HistoryStorageMaintainTask
{
    private static final Logger log = LoggerFactory.getLogger(HistoryStorageMaintainTask.class);

    @Resource
    private HistoryStore historyStore;

    /** run daily at 02:30 */
    @Scheduled(cron = "0 30 2 * * ?")
    public void purgeExpired()
    {
        try
        {
            historyStore.purgeExpired();
        }
        catch (Exception e)
        {
            log.error("history retention task failed: {}", e.getMessage(), e);
        }
    }
}
