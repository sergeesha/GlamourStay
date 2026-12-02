package com.ruzievaepifanova.glamourstay.service;

import java.time.LocalDate;

final class BookingValidation {
    private BookingValidation() { }

    static void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Дата выезда должна быть позже даты заезда");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Дата заезда не может быть в прошлом");
        }
    }

    static void validateGuestCount(int guestCount) {
        if (guestCount <= 0) {
            throw new IllegalArgumentException("Количество гостей должно быть больше нуля");
        }
    }
}
