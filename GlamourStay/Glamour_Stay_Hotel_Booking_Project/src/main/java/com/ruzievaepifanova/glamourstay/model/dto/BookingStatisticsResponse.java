package com.ruzievaepifanova.glamourstay.model.dto;

import java.math.BigDecimal;
import java.util.Map;

public record BookingStatisticsResponse(
        long totalBookings,
        BigDecimal totalAmount,
        Map<String, Long> byStatus
) { }
