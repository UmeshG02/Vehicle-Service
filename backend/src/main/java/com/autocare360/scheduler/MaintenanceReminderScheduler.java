package com.autocare360.scheduler;

import com.autocare360.service.ReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceReminderScheduler.class);
    private final ReminderService reminderService;

    public MaintenanceReminderScheduler(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    // Runs daily at 08:00 AM server timezone
    @Scheduled(cron = "0 0 8 * * *")
    public void checkDueMaintenanceReminders() {
        try {
            int count = reminderService.processScheduledReminders();
            if (count > 0) {
                log.info("MaintenanceReminderScheduler dispatched {} reminder notification(s).", count);
            }
        } catch (Exception ex) {
            log.error("Error running scheduled maintenance reminder job", ex);
        }
    }
}
