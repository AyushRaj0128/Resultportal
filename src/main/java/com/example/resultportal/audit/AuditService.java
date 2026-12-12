package com.example.resultportal.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void log(Long actorUserId, String action, String entityType, Long entityId, Object detailsObj) {
        String detailsJson = null;
        if (detailsObj != null) {
            try {
                detailsJson = detailsObj instanceof String s ? s : objectMapper.writeValueAsString(detailsObj);
            } catch (JsonProcessingException e) {
                detailsJson = String.valueOf(detailsObj);
            }
        }
        AuditLog entry = AuditLog.builder()
                .actorUserId(actorUserId)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .details(detailsJson)
                .createdAt(LocalDateTime.now())
                .build();
        auditLogRepository.save(entry);
    }

    public void logSimple(Long actorUserId, String action, String entityType, Long entityId, String message) {
        log(actorUserId, action, entityType, entityId, Map.of("message", message));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String entityType, String action, Long actorUserId, Pageable pageable) {
        return auditLogRepository.search(
                entityType != null && !entityType.isBlank() ? entityType : null,
                action != null && !action.isBlank() ? action : null,
                actorUserId,
                pageable
        );
    }
}
