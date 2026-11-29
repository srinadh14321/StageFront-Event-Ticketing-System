package com.stagefront.notificationservice.repository;

import com.stagefront.notificationservice.entity.Notification;
import com.stagefront.notificationservice.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserEmailOrderBySentAtDesc(String userEmail);

    List<Notification> findByUserEmailAndIsReadFalseOrderBySentAtDesc(String userEmail);

    long countByUserEmailAndIsReadFalse(String userEmail);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = CURRENT_TIMESTAMP WHERE n.userEmail = :email AND n.isRead = false")
    int markAllReadByEmail(String email);

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.isRead = false")
    long countTotalUnread();

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.type = :type")
    long countByType(NotificationType type);
}
