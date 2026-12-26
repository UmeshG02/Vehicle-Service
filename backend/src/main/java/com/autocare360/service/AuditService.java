package com.autocare360.service;

import com.autocare360.entity.AuditLog;
import com.autocare360.entity.User;
import com.autocare360.repository.AuditLogRepository;
import com.autocare360.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(Long actorId, String actorEmail, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        if (actorId != null) {
            User actor = userRepository.getReferenceById(actorId);
            log.setActor(actor);
        }
        log.setActorEmail(actorEmail);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 1490 ? details.substring(0, 1490) : details);
        auditLogRepository.save(log);
    }
}
