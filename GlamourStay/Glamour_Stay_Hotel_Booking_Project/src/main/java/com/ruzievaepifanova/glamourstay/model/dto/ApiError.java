package com.ruzievaepifanova.glamourstay.model.dto;

import java.time.LocalDateTime;

public record ApiError(String error, String message, LocalDateTime timestamp) { }
