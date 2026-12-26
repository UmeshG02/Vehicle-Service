package com.autocare360.service;

import com.autocare360.dto.BillingDtos.NotificationResponse;
import com.autocare360.entity.Notification;
import com.autocare360.entity.User;
import com.autocare360.enums.Role;
import com.autocare360.repository.NotificationRepository;
import com.autocare360.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public Notification notifyUser(User recipient, String eventType, String title, String message,
                                   String entityType, Long entityId, String linkUrl) {
        Notification n = new Notification();
        n.setUser(recipient);
        n.setEventType(eventType);
        n.setTitle(title);
        n.setMessage(message);
        n.setEntityType(entityType);
        n.setEntityId(entityId);
        n.setLinkUrl(linkUrl);
        n = notificationRepository.save(n);

        NotificationResponse payload = new NotificationResponse(
                n.getId(), n.getEventType(), n.getTitle(), n.getMessage(),
                n.getEntityType(), n.getEntityId(), n.getLinkUrl(), n.isReadFlag(), n.getCreatedAt()
        );
        String email = recipient.getEmail();
        publishAfterCommit(() -> {
            try {
                messagingTemplate.convertAndSendToUser(email, "/queue/notifications", payload);
            } catch (Exception ex) {
                log.debug("WebSocket notification delivery skipped: {}", ex.getMessage());
            }
        });
        return n;
    }

    @Transactional
    public void notifyRole(Role role, String eventType, String title, String message,
                           String entityType, Long entityId, String linkUrl) {
        List<User> recipients = userRepository.findByRoleAndActiveTrue(role);
        for (User u : recipients) {
            notifyUser(u, eventType, title, message, entityType, entityId, linkUrl);
        }
    }

    private void publishAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
