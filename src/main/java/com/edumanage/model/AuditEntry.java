package com.edumanage.model;

import java.time.LocalDateTime;

public record AuditEntry(
        long id,
        Integer actorUserId,
        String actor,
        String entityTable,
        String operation,
        String entityId,
        LocalDateTime occurredAt) {}
