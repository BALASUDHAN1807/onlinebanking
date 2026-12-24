package com.kdbank.model;

import java.time.LocalDateTime;

public record AuditEvent(String username, String event, String detail, String ip, LocalDateTime createdAt) { }
