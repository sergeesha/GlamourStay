package com.ruzievaepifanova.glamourstay.model.dto;

import java.math.BigDecimal;

public record HotelResponse(
        Long id,
        String name,
        String city,
        String address,
        int roomCount,
        BigDecimal fromPrice
) { }
