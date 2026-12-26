package com.autocare360.service;

import com.autocare360.dto.ServiceDtos.LiveStatusEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class RealtimeEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RealtimeEventPublisher.class);
    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishStatusUpdate(LiveStatusEvent event) {
        Runnable send = () -> {
            try {
                messagingTemplate.convertAndSend("/topic/service-requests/" + event.serviceRequestId(), event);
                messagingTemplate.convertAndSend("/topic/staff/service-updates", event);
            } catch (Exception ex) {
                log.debug("WebSocket status broadcast skipped: {}", ex.getMessage());
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}
