package com.ruzievaepifanova.glamourstay.model.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingTest {

    @Test
    void calculatesPriceFromNumberOfNights() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");
        Room room = new Room("101", type, 2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");
        Booking booking = new Booking(room, client,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                2, new BigDecimal("4200.00"));

        assertEquals(3, booking.getNights());
        assertEquals(new BigDecimal("12600.00"), booking.calculateTotal());
    }


    @Test
    void bookingRejectsInvalidDateRange() {
        Room room = new Room("101", new RoomType("Стандарт", "Обычный номер"),
                2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");

        assertThrows(IllegalArgumentException.class, () -> new Booking(room, client,
                LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 1),
                2, new BigDecimal("4200.00")));
    }

    @Test
    void bookingRejectsGuestCountAboveRoomCapacity() {
        Room room = new Room("101", new RoomType("Стандарт", "Обычный номер"),
                2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");

        assertThrows(IllegalArgumentException.class, () -> new Booking(room, client,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                3, new BigDecimal("4200.00")));
    }

    @Test
    void detectsOverlappingDatesButAllowsNeighbouringDates() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");
        Room room = new Room("101", type, 2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");
        Booking booking = new Booking(room, client,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                2, new BigDecimal("4200.00"));

        assertTrue(booking.overlaps(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 5)));
        assertFalse(booking.overlaps(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 7)));
    }

    @Test
    void bookingStateCannotSkipCreatedStateOrConfirmTwice() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");
        Room room = new Room("101", type, 2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");
        Booking booking = new Booking(room, client,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                2, new BigDecimal("4200.00"));

        booking.confirm();
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertThrows(IllegalStateException.class, booking::confirm);
    }
    @Test
    void cancelledBookingCannotBeConfirmedAgain() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");
        Room room = new Room("101", type, 2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");
        Booking booking = new Booking(room, client,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4),
                2, new BigDecimal("4200.00"));

        booking.cancel();

        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertThrows(IllegalStateException.class, booking::confirm);
    }

    @Test
    void completedBookingCannotBeCancelled() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");
        Room room = new Room("101", type, 2, new BigDecimal("4200.00"));
        Client client = new Client("Анна Смирнова", "anna@example.com");
        LocalDate checkOut = LocalDate.now().minusDays(1);
        Booking booking = new Booking(room, client, checkOut.minusDays(3), checkOut,
                2, new BigDecimal("4200.00"));

        booking.confirm();
        booking.complete();

        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertThrows(IllegalStateException.class, booking::cancel);
    }

}
