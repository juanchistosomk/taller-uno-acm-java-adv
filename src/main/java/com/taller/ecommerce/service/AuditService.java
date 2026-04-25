package com.taller.ecommerce.service;

import com.taller.ecommerce.entity.AuditLog;
import com.taller.ecommerce.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;


    public void logEvent(String action, String entity, Long entityId, Long userId, String details) {
        AuditLog auditLog = AuditLog.builder()
                .action(action)
                .entity(entity)
                .entityId(entityId)
                .userId(userId)
                .details(details)
                .build();

        auditLogRepository.save(auditLog);
        log.info("Audit: [{}] {} - Entity: {}({}) - User: {} - {}",
                action, entity, entity, entityId, userId, details);
    }
}
