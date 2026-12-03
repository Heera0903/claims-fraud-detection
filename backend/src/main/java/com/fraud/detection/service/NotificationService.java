package com.fraud.detection.service;

import com.fraud.detection.dto.notification.NotificationDto;
import com.fraud.detection.entity.Notification;
import com.fraud.detection.entity.User;
import com.fraud.detection.exception.ResourceNotFoundException;
import com.fraud.detection.repository.NotificationRepository;
import com.fraud.detection.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Smart notifications: created by the case workflow and analysis pipeline,
 * delivered to the authenticated user's notification center.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NotificationDto notify(Long userId, Notification.Type type, String title, String message) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type.name());
        notification.setTitle(truncate(title, 200));
        notification.setMessage(truncate(message, 500));
        notification.setRead(false);
        return NotificationDto.from(notificationRepository.save(notification));
    }

    @Transactional
    public void notifyManagers(Notification.Type type, String title, String message) {
        for (User manager : userRepository.findByRoleAndEnabledTrue(User.Role.MANAGER)) {
            notify(manager.getId(), type, title, message);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> listFor(Long userId, int limit) {
        if (userId == null) {
            return List.of();
        }
        int safeLimit = Math.max(1, Math.min(limit <= 0 ? 50 : limit, 200));
        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, safeLimit))
                .stream().map(NotificationDto::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return userId == null ? 0 : notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        if (userId == null || !userId.equals(notification.getUserId())) {
            throw new AccessDeniedException("You do not have access to this notification.");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllRead(Long userId) {
        if (userId == null) {
            return;
        }
        for (Notification notification : notificationRepository.findByUserIdAndReadFalse(userId)) {
            notification.setRead(true);
        }
    }

    private static String truncate(String text, int max) {
        if (!StringUtils.hasText(text) || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}
