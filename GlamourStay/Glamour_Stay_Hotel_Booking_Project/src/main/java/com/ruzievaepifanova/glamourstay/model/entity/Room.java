package com.ruzievaepifanova.glamourstay.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(name = "rooms", uniqueConstraints = {
        @UniqueConstraint(name = "uk_room_hotel_number", columnNames = {"hotel_id", "number"})
})
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "number", nullable = false, length = 20)
    private String number;

    // Многие номера относятся к одному отелю. Это владеющая сторона связи: здесь хранится внешний ключ.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    // У каждого номера один тип, а у типа может быть много номеров.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "price_per_night", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerNight;

    protected Room() {
        // Пустой конструктор нужен JPA.
    }

    public Room(String number, RoomType roomType, int capacity, BigDecimal pricePerNight) {
        updateDetails(number, roomType, capacity, pricePerNight);
    }

    public void updateDetails(String number, RoomType roomType, int capacity, BigDecimal pricePerNight) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Номер комнаты не должен быть пустым");
        }
        if (roomType == null) {
            throw new IllegalArgumentException("Тип номера обязателен");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Вместимость должна быть больше нуля");
        }
        if (pricePerNight == null || pricePerNight.signum() <= 0) {
            throw new IllegalArgumentException("Цена за ночь должна быть больше нуля");
        }
        this.number = number.trim();
        // При смене типа номера не забываем обновить обе стороны связи.
        RoomType previousType = this.roomType;
        this.roomType = roomType;
        if (previousType != roomType) {
            if (previousType != null) previousType.removeRoomReference(this);
            roomType.addRoomReference(this);
        }
        this.capacity = capacity;
        this.pricePerNight = pricePerNight;
    }

    // Это правило относится к самому номеру, а не к HTTP-запросу.
    // Поведение доменного объекта: номер сам проверяет, помещается ли указанное число гостей.
    public boolean canAccommodate(int guestCount) {
        return guestCount > 0 && guestCount <= capacity;
    }

    // Назначаем отель и синхронизируем коллекции по обеим сторонам связи.
    public void assignHotel(Hotel hotel) {
        if (this.hotel == hotel) return;
        Hotel previousHotel = this.hotel;
        this.hotel = hotel;
        if (previousHotel != null) previousHotel.removeRoomReference(this);
        if (hotel != null) hotel.addRoomReference(this);
    }

    // Перед удалением убираем номер из обратных коллекций родителей.
    // Сами ссылки здесь не обнуляем: поля связи обязательны в БД, удаляется вся запись.
    public void removeFromParentCollectionsBeforeDelete() {
        if (hotel != null) hotel.removeRoomReference(this);
        if (roomType != null) roomType.removeRoomReference(this);
    }
    public Long getId() { return id; }
    public String getNumber() { return number; }
    public Hotel getHotel() { return hotel; }
    public RoomType getRoomType() { return roomType; }
    public int getCapacity() { return capacity; }
    public BigDecimal getPricePerNight() { return pricePerNight; }

    @Override
    // Для сущности равенство определяется ID; hashCode стабилен и до, и после сохранения.
    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        Room room = (Room) object;
        return id != null && id.equals(room.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Room{id=" + id + ", number='" + number + "', capacity=" + capacity + "}";
    }
}
