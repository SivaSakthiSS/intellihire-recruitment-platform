package com.intellihire.notification.service;

import com.intellihire.common.PageResponse;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.notification.dto.NotificationResponse;
import com.intellihire.notification.entity.Notification;
import com.intellihire.notification.entity.NotificationType;
import com.intellihire.notification.repository.NotificationRepository;
import com.intellihire.user.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User recipient, NotificationType type, String title, String message,
                       String referenceType, Long referenceId) {
        notificationRepository.save(new Notification(recipient, type, title, message, referenceType, referenceId));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listMyNotifications(Long userId, Pageable pageable) {
        return PageResponse.from(
                notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                        .map(NotificationResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllReadByUserId(userId);
    }
}
