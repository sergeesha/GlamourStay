package com.ruzievaepifanova.glamourstay.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record BookingRequest(
        @NotNull(message = "Выберите клиента") Long clientId,
        @NotNull(message = "Выберите номер") Long roomId,
        @NotNull(message = "Укажите дату заезда") LocalDate checkIn,
        @NotNull(message = "Укажите дату выезда") LocalDate checkOut,
        @Positive(message = "Количество гостей должно быть больше нуля") int guestCount
) { }
