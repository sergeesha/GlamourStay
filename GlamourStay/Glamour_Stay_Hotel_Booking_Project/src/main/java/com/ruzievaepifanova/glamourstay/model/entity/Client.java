package com.ruzievaepifanova.glamourstay.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Entity
@Table(name = "clients")
public class Client {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    // List удобен для списка бронирований клиента; связь хранится с другой стороны в Booking.client.
    @OneToMany(mappedBy = "client")
    private List<Booking> bookings = new ArrayList<>();

    protected Client() {
        // Пустой конструктор нужен JPA.
    }

    public Client(String fullName, String email) {
        updateDetails(fullName, email);
    }

    public void updateDetails(String fullName, String email) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Имя клиента не должно быть пустым");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Укажите корректный email");
        }
        this.fullName = fullName.trim();
        this.email = email.trim().toLowerCase(Locale.ROOT);
    }

    // Инкапсуляция: список закрыт, изменить его можно только через этот метод.
    public void addBooking(Booking booking) {
        // Защищаем список от случайного повторного добавления одного объекта.
        // Здесь == уместен: проверяем, не добавили ли ту же самую ссылку повторно.
        if (bookings.stream().noneMatch(existing -> existing == booking)) {
            bookings.add(booking);
        }
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public List<Booking> getBookings() { return List.copyOf(bookings); }

    @Override
    // equals сравнивает сохранённых клиентов по Long ID через equals, а не по ссылке.
    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        Client client = (Client) object;
        return id != null && id.equals(client.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Client{id=" + id + ", fullName='" + fullName + "'}";
    }
}
