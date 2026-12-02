package com.ruzievaepifanova.glamourstay.model.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomTest {

    @Test
    void roomMustHavePositiveCapacityAndPrice() {
        RoomType type = new RoomType("Стандарт", "Обычный номер");

        assertThrows(IllegalArgumentException.class,
                () -> new Room("101", type, 0, new BigDecimal("4200.00")));
        assertThrows(IllegalArgumentException.class,
                () -> new Room("101", type, 2, BigDecimal.ZERO));
    }

    @Test
    void capacityCheckRejectsZeroAndTooManyGuests() {
        Room room = new Room("101", new RoomType("Стандарт", "Обычный номер"),
                2, new BigDecimal("4200.00"));

        assertTrue(room.canAccommodate(1));
        assertTrue(room.canAccommodate(2));
        assertFalse(room.canAccommodate(0));
        assertFalse(room.canAccommodate(3));
    }

    @Test
    void assigningRoomKeepsBothSidesOfHotelAndRoomTypeRelationshipsInSync() {
        RoomType standard = new RoomType("Стандарт", "Обычный номер");
        RoomType deluxe = new RoomType("Делюкс", "Больше пространства");
        Hotel firstHotel = new Hotel("First Hotel", "Прага", "Улица 1");
        Hotel secondHotel = new Hotel("Second Hotel", "Рига", "Улица 2");
        Room room = new Room("101", standard, 2, new BigDecimal("4200.00"));

        firstHotel.addRoom(room);
        assertEquals(1, firstHotel.getRooms().size());
        assertEquals(1, standard.getRooms().size());

        room.assignHotel(secondHotel);
        room.updateDetails("101", deluxe, 2, new BigDecimal("4500.00"));

        assertTrue(firstHotel.getRooms().isEmpty());
        assertEquals(1, secondHotel.getRooms().size());
        assertTrue(standard.getRooms().isEmpty());
        assertEquals(1, deluxe.getRooms().size());
        assertEquals(secondHotel, room.getHotel());
    }
}
