package com.intellihire.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.audit.entity.AuditLog;
import com.intellihire.audit.repository.AuditLogRepository;
import com.intellihire.common.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    public record AuditLogResponse(
            Long id,
            Long actorUserId,
            String action,
            String entityType,
            Long entityId,
            String detailsJson,
            Instant createdAt
    ) {
        public static AuditLogResponse from(AuditLog log) {
            return new AuditLogResponse(
                    log.getId(),
                    log.getActorUserId(),
                    log.getAction(),
                    log.getEntityType(),
                    log.getEntityId(),
                    log.getDetailsJson(),
                    log.getCreatedAt()
            );
        }
    }

    @Transactional
    public void record(Long actorUserId, String action, String entityType, Long entityId, Map<String, Object> details) {
        String json = null;
        if (details != null && !details.isEmpty()) {
            try {
                json = objectMapper.writeValueAsString(details);
            } catch (JsonProcessingException ex) {
                json = "{}";
            }
        }
        auditLogRepository.save(new AuditLog(actorUserId, action, entityType, entityId, json, null));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> listLogs(Pageable pageable) {
        return PageResponse.from(
                auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
                        .map(AuditLogResponse::from)
        );
    }
}
