package com.ruzievaepifanova.glamourstay.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruzievaepifanova.glamourstay.exception.BusinessRuleException;
import com.ruzievaepifanova.glamourstay.exception.EntityNotFoundException;
import com.ruzievaepifanova.glamourstay.model.dto.BookingRequest;
import com.ruzievaepifanova.glamourstay.model.dto.BookingResponse;
import com.ruzievaepifanova.glamourstay.model.dto.BookingStatisticsResponse;
import com.ruzievaepifanova.glamourstay.model.entity.Booking;
import com.ruzievaepifanova.glamourstay.model.entity.BookingStatus;
import com.ruzievaepifanova.glamourstay.model.entity.Client;
import com.ruzievaepifanova.glamourstay.model.entity.Room;
import com.ruzievaepifanova.glamourstay.repository.BookingRepository;
import com.ruzievaepifanova.glamourstay.repository.ClientRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class BookingService {
    private final BookingRepository bookingRepository;
    private final ClientRepository clientRepository;
    private final RoomRepository roomRepository;

    public BookingService(BookingRepository bookingRepository, ClientRepository clientRepository,
                          RoomRepository roomRepository) {
        this.bookingRepository = bookingRepository;
        this.clientRepository = clientRepository;
        this.roomRepository = roomRepository;
    }

    /**
     * Создаёт бронирование.
     * Параметр request содержит ID клиента и номера, даты и число гостей.
     * Шаги: проверить даты и гостей → загрузить клиента и номер → проверить вместимость
     * и пересечения → создать Booking (он рассчитает стоимость) → сохранить через Repository
     * → преобразовать сущность в BookingResponse. Возвращается DTO с ID и рассчитанной суммой.
     */
    public BookingResponse createBooking(BookingRequest request) {
        BookingValidation.validateDates(request.checkIn(), request.checkOut());
        BookingValidation.validateGuestCount(request.guestCount());

        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> new EntityNotFoundException("Клиент", request.clientId(), "не найден"));
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new EntityNotFoundException("Номер", request.roomId(), "не найден"));

        // Сначала проверяем вместимость. Номер не должен вмещать больше гостей, чем указано.
        if (!room.canAccommodate(request.guestCount())) {
            throw new BusinessRuleException("Вместимость номера — " + room.getCapacity()
                    + ", гостей указано: " + request.guestCount());
        }

        // Проверяем пересечения с уже созданными/подтверждёнными бронированиями.
        boolean hasOverlap = bookingRepository.findByRoom_Id(room.getId()).stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .anyMatch(booking -> booking.overlaps(request.checkIn(), request.checkOut()));
        if (hasOverlap) throw new BusinessRuleException("Этот номер уже занят на выбранные даты");

        Booking booking = new Booking(room, client, request.checkIn(), request.checkOut(),
                request.guestCount(), room.getPricePerNight());
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findBookings(Long clientId, Long hotelId, BookingStatus status) {
        // Все фильтры находятся в Service, Controller только передаёт параметры.
        return bookingRepository.findAll().stream()
                // ID — объект Long, поэтому сравниваем значения через equals, а не оператором ==.
                .filter(booking -> clientId == null || booking.getClient().getId().equals(clientId))
                .filter(booking -> hotelId == null || booking.getRoom().getHotel().getId().equals(hotelId))
                .filter(booking -> status == null || booking.getStatus() == status)
                .sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
                .map(this::toResponse)
                .toList();
    }

    public BookingResponse confirmBooking(Long id) {
        return updateStatus(id, Booking::confirm);
    }

    public BookingResponse cancelBooking(Long id) {
        return updateStatus(id, Booking::cancel);
    }

    @Transactional(readOnly = true)
    public BookingStatisticsResponse getStatistics(Long hotelId, LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("Дата окончания периода не может быть раньше начала");
        }
        List<Booking> selected = bookingRepository.findAll().stream()
                .filter(booking -> hotelId == null || booking.getRoom().getHotel().getId().equals(hotelId))
                .filter(booking -> from == null || !booking.getCheckIn().isBefore(from))
                .filter(booking -> to == null || !booking.getCheckIn().isAfter(to))
                .toList();

        // Группировка по статусам: один из обязательных примеров Stream API.
        // Map связывает название статуса с числом бронирований; groupingBy + counting выполняют группировку.
        Map<String, Long> byStatus = selected.stream()
                .collect(Collectors.groupingBy(booking -> booking.getStatus().name(), Collectors.counting()));

        // Отменённые бронирования не входят в общую стоимость действующих заказов.
        // reduce — терминальная операция: складывает суммы в одно значение.
        BigDecimal totalAmount = selected.stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .map(Booking::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new BookingStatisticsResponse(selected.size(), totalAmount, byStatus);
    }

    private Booking findEntity(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Бронирование", id, "не найдено"));
    }

    // Consumer задаёт действие над Booking: сюда передаются Booking::confirm или Booking::cancel.
    // Это пример полиморфизма через общий интерфейс действия.
    private BookingResponse updateStatus(Long id, Consumer<Booking> action) {
        Booking booking = findEntity(id);
        try {
            action.accept(booking);
        } catch (IllegalStateException exception) {
            // Переводим ошибку состояния доменного объекта в общее бизнес-исключение для HTTP 409.
            throw new BusinessRuleException(exception.getMessage());
        }
        return toResponse(bookingRepository.save(booking));
    }

    private BookingResponse toResponse(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getClient().getId(),
                booking.getClient().getFullName(), booking.getRoom().getId(), booking.getRoom().getNumber(),
                booking.getRoom().getHotel().getName(), booking.getCheckIn(), booking.getCheckOut(),
                booking.getNights(), booking.getGuestCount(), booking.getPricePerNight(), booking.getTotal(),
                booking.getStatus(), booking.getCreatedAt());
    }
}
