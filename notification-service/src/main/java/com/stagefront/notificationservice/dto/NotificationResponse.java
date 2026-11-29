package com.stagefront.notificationservice.dto;

import com.stagefront.notificationservice.entity.Notification;
import com.stagefront.notificationservice.entity.NotificationType;
import java.time.LocalDateTime;

public class NotificationResponse {
    private Long id;
    private String userEmail;
    private String title;
    private String message;
    private NotificationType type;
    private Long referenceId;
    private String referenceType;
    private Boolean isRead;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;

    public static NotificationResponse from(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.id = n.getId();
        r.userEmail = n.getUserEmail();
        r.title = n.getTitle();
        r.message = n.getMessage();
        r.type = n.getType();
        r.referenceId = n.getReferenceId();
        r.referenceType = n.getReferenceType();
        r.isRead = n.getIsRead();
        r.sentAt = n.getSentAt();
        r.readAt = n.getReadAt();
        return r;
    }

    public Long getId() { return id; }
    public String getUserEmail() { return userEmail; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public NotificationType getType() { return type; }
    public Long getReferenceId() { return referenceId; }
    public String getReferenceType() { return referenceType; }
    public Boolean getIsRead() { return isRead; }
    public LocalDateTime getSentAt() { return sentAt; }
    public LocalDateTime getReadAt() { return readAt; }
}
