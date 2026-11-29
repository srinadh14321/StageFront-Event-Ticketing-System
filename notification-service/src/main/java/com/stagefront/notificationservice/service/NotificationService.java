package com.stagefront.notificationservice.service;

import com.stagefront.notificationservice.dto.NotificationRequest;
import com.stagefront.notificationservice.dto.NotificationResponse;
import com.stagefront.notificationservice.dto.NotificationStatsResponse;
import com.stagefront.notificationservice.entity.Notification;
import com.stagefront.notificationservice.entity.NotificationType;
import com.stagefront.notificationservice.exception.ResourceNotFoundException;
import com.stagefront.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository repo;

    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }

    /** Send a notification (stores in DB + logs as email simulation) */
    @Transactional
    public NotificationResponse sendNotification(NotificationRequest req) {
        Notification n = new Notification();
        n.setUserEmail(req.getUserEmail());
        n.setTitle(req.getTitle());
        n.setMessage(req.getMessage());
        n.setType(req.getType());
        n.setReferenceId(req.getReferenceId());
        n.setReferenceType(req.getReferenceType());
        n.setIsRead(false);
        Notification saved = repo.save(n);
        simulateEmailDelivery(saved);
        return NotificationResponse.from(saved);
    }

    /** Async helper to simulate email delivery */
    @Async
    public void simulateEmailDelivery(Notification n) {
        log.info("📧 [EMAIL SENT] To: {} | Subject: {} | Type: {} | RefId: {}",
                n.getUserEmail(), n.getTitle(), n.getType(), n.getReferenceId());
    }

    /** Convenience: send booking confirmation */
    @Transactional
    public void sendBookingConfirmation(String userEmail, Long bookingId, String eventName, int seats) {
        NotificationRequest req = new NotificationRequest();
        req.setUserEmail(userEmail);
        req.setTitle("Booking Confirmed! 🎫");
        req.setMessage(String.format(
                "Your booking for '%s' is confirmed! %d seat(s) reserved. Booking ID: #%d",
                eventName, seats, bookingId));
        req.setType(NotificationType.BOOKING_CONFIRMED);
        req.setReferenceId(bookingId);
        req.setReferenceType("BOOKING");
        sendNotification(req);
    }

    /** Convenience: send booking cancellation */
    @Transactional
    public void sendBookingCancellation(String userEmail, Long bookingId, String eventName) {
        NotificationRequest req = new NotificationRequest();
        req.setUserEmail(userEmail);
        req.setTitle("Booking Cancelled ❌");
        req.setMessage(String.format(
                "Your booking #%d for '%s' has been cancelled. Seats have been released.",
                bookingId, eventName));
        req.setType(NotificationType.BOOKING_CANCELLED);
        req.setReferenceId(bookingId);
        req.setReferenceType("BOOKING");
        sendNotification(req);
    }

    /** Get all notifications for a user */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String email) {
        return repo.findByUserEmailOrderBySentAtDesc(email).stream()
                .map(NotificationResponse::from).collect(Collectors.toList());
    }

    /** Get unread notifications for a user */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUnreadNotifications(String email) {
        return repo.findByUserEmailAndIsReadFalseOrderBySentAtDesc(email).stream()
                .map(NotificationResponse::from).collect(Collectors.toList());
    }

    /** Get single notification */
    @Transactional(readOnly = true)
    public NotificationResponse getById(Long id) {
        return NotificationResponse.from(findOrThrow(id));
    }

    /** Mark single notification as read */
    @Transactional
    public NotificationResponse markAsRead(Long id, String email) {
        Notification n = findOrThrow(id);
        if (!n.getUserEmail().equals(email)) {
            throw new ResourceNotFoundException("Notification not found for this user");
        }
        n.setIsRead(true);
        n.setReadAt(LocalDateTime.now());
        return NotificationResponse.from(repo.save(n));
    }

    /** Mark all as read for user */
    @Transactional
    public int markAllRead(String email) {
        return repo.markAllReadByEmail(email);
    }

    /** Delete notification */
    @Transactional
    public void delete(Long id, String email, String role) {
        Notification n = findOrThrow(id);
        if (!"ADMIN".equals(role) && !n.getUserEmail().equals(email)) {
            throw new ResourceNotFoundException("Notification not found for this user");
        }
        repo.deleteById(id);
    }

    /** Get all — ADMIN only */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getAll() {
        return repo.findAll().stream().map(NotificationResponse::from).collect(Collectors.toList());
    }

    /** Stats — ADMIN only */
    @Transactional(readOnly = true)
    public NotificationStatsResponse getStats() {
        long total = repo.count();
        long unread = repo.countTotalUnread();
        Map<String, Long> byType = new LinkedHashMap<>();
        Arrays.stream(NotificationType.values()).forEach(t ->
                byType.put(t.name(), repo.countByType(t)));
        return new NotificationStatsResponse(total, unread, byType);
    }

    private Notification findOrThrow(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }
}
