package com.stagefront.notificationservice.dto;

import java.util.Map;

public class NotificationStatsResponse {
    private long totalNotifications;
    private long unreadNotifications;
    private long readNotifications;
    private Map<String, Long> byType;

    public NotificationStatsResponse(long total, long unread, Map<String, Long> byType) {
        this.totalNotifications = total;
        this.unreadNotifications = unread;
        this.readNotifications = total - unread;
        this.byType = byType;
    }

    public long getTotalNotifications() { return totalNotifications; }
    public long getUnreadNotifications() { return unreadNotifications; }
    public long getReadNotifications() { return readNotifications; }
    public Map<String, Long> getByType() { return byType; }
}
