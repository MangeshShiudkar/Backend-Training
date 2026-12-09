package com.training.orders.activity;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {
    private final ActivityLogService activityLog;

    public ActivityController(ActivityLogService activityLog) {
        this.activityLog = activityLog;
    }

    @GetMapping
    public List<ActivityLogService.ActivityEntry> getRecentActivity() {
        return activityLog.recent();
    }
}