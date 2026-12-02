package com.ruzievaepifanova.glamourstay.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "room_types")
public class RoomType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(length = 300)
    private String description;

    // Set хранит уникальные ссылки на номера этого типа; обратная сторона связи описана в Room.
    @OneToMany(mappedBy = "roomType")
    private Set<Room> rooms = new LinkedHashSet<>();

    protected RoomType() {
        // Пустой конструктор нужен JPA.
    }

    public RoomType(String name, String description) {
        updateDetails(name, description);
    }

    public void updateDetails(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название типа номера не должно быть пустым");
        }
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
    }

    // Синхронизируем обратную сторону связи с Room.
    void addRoomReference(Room room) {
        rooms.add(room); // Set не позволяет добавить один объект повторно.
    }

    void removeRoomReference(Room room) {
        rooms.remove(room);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    // Возвращаем неизменяемую копию, чтобы внешний код не менял внутреннюю коллекцию напрямую.
    public Set<Room> getRooms() { return Collections.unmodifiableSet(new LinkedHashSet<>(rooms)); }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        RoomType roomType = (RoomType) object;
        return id != null && id.equals(roomType.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "RoomType{id=" + id + ", name='" + name + "'}";
    }
}
