package com.ruzievaepifanova.glamourstay.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingValidationTest {

    @Test
    void acceptsFutureDatesAndPositiveGuestCount() {
        assertDoesNotThrow(() -> BookingValidation.validateDates(
                LocalDate.now().plusDays(1), LocalDate.now().plusDays(3)));
        assertDoesNotThrow(() -> BookingValidation.validateGuestCount(2));
    }

    @Test
    void rejectsPastCheckInAndInvalidDateOrder() {
        assertThrows(IllegalArgumentException.class, () -> BookingValidation.validateDates(
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2)));
        assertThrows(IllegalArgumentException.class, () -> BookingValidation.validateDates(
                LocalDate.now().plusDays(3), LocalDate.now().plusDays(2)));
    }

    @Test
    void rejectsZeroOrNegativeGuestCount() {
        assertThrows(IllegalArgumentException.class, () -> BookingValidation.validateGuestCount(0));
        assertThrows(IllegalArgumentException.class, () -> BookingValidation.validateGuestCount(-1));
    }
}
