package com.ruzievaepifanova.glamourstay.model.dto;

import java.math.BigDecimal;

public record RoomResponse(
        Long id,
        Long hotelId,
        String hotelName,
        String number,
        Long roomTypeId,
        String roomTypeName,
        int capacity,
        BigDecimal pricePerNight
) { }
