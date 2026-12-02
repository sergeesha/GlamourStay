package com.ruzievaepifanova.glamourstay.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruzievaepifanova.glamourstay.exception.BusinessRuleException;
import com.ruzievaepifanova.glamourstay.exception.EntityNotFoundException;
import com.ruzievaepifanova.glamourstay.model.dto.RoomRequest;
import com.ruzievaepifanova.glamourstay.model.dto.RoomResponse;
import com.ruzievaepifanova.glamourstay.model.entity.Booking;
import com.ruzievaepifanova.glamourstay.model.entity.BookingStatus;
import com.ruzievaepifanova.glamourstay.model.entity.Hotel;
import com.ruzievaepifanova.glamourstay.model.entity.Room;
import com.ruzievaepifanova.glamourstay.model.entity.RoomType;
import com.ruzievaepifanova.glamourstay.repository.BookingRepository;
import com.ruzievaepifanova.glamourstay.repository.HotelRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomTypeRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class RoomService {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final BookingRepository bookingRepository;

    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository,
                       RoomTypeRepository roomTypeRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findHotelRooms(Long hotelId, Integer capacity,
                                             BigDecimal minPrice, BigDecimal maxPrice) {
        if (!hotelRepository.existsById(hotelId)) {
            throw new EntityNotFoundException("Отель", hotelId, "не найден");
        }
        if (capacity != null && capacity <= 0) {
            throw new IllegalArgumentException("Вместимость должна быть больше нуля");
        }
        if ((minPrice != null && minPrice.signum() < 0)
                || (maxPrice != null && maxPrice.signum() < 0)) {
            throw new IllegalArgumentException("Цена не может быть отрицательной");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Минимальная цена не может быть больше максимальной");
        }
        // Промежуточные операции filter/sorted/map формируют результат; toList() завершает Stream.
        return roomRepository.findByHotel_Id(hotelId).stream()
                .filter(room -> capacity == null || room.getCapacity() >= capacity)
                .filter(room -> minPrice == null || room.getPricePerNight().compareTo(minPrice) >= 0)
                .filter(room -> maxPrice == null || room.getPricePerNight().compareTo(maxPrice) <= 0)
                .sorted(Comparator.comparing(Room::getPricePerNight))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailableRooms(Long hotelId, LocalDate checkIn, LocalDate checkOut,
                                                  int guestCount) {
        BookingValidation.validateDates(checkIn, checkOut);
        BookingValidation.validateGuestCount(guestCount);
        if (hotelId != null && !hotelRepository.existsById(hotelId)) {
            throw new EntityNotFoundException("Отель", hotelId, "не найден");
        }

        // Не показываем номера, в которых есть хотя бы одно пересекающееся неотменённое бронирование.
        return roomRepository.findAll().stream()
                .filter(room -> hotelId == null || room.getHotel().getId().equals(hotelId))
                .filter(room -> room.canAccommodate(guestCount))
                .filter(room -> bookingRepository.findByRoom_Id(room.getId()).stream()
                        .noneMatch(booking -> booking.getStatus() != BookingStatus.CANCELLED
                                && booking.overlaps(checkIn, checkOut)))
                .sorted(Comparator.comparing(Room::getPricePerNight))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findCheapestAvailableRoom(Long hotelId, LocalDate checkIn,
                                                   LocalDate checkOut, int guestCount) {
        // min — терминальная операция поиска элемента с минимальной ценой.
        return findAvailableRooms(hotelId, checkIn, checkOut, guestCount).stream()
                .min(Comparator.comparing(RoomResponse::pricePerNight))
                .orElseThrow(() -> new BusinessRuleException("На эти даты свободных номеров нет"));
    }

    public RoomResponse createRoom(Long hotelIdFromPath, RoomRequest request) {
        if (!hotelIdFromPath.equals(request.hotelId())) {
            throw new IllegalArgumentException("hotelId в адресе и теле запроса должны совпадать");
        }
        Hotel hotel = hotelRepository.findById(request.hotelId())
                .orElseThrow(() -> new EntityNotFoundException("Отель", request.hotelId(), "не найден"));
        RoomType type = roomTypeRepository.findById(request.roomTypeId())
                .orElseThrow(() -> new EntityNotFoundException("Тип номера", request.roomTypeId(), "не найден"));
        if (roomRepository.existsByHotel_IdAndNumberIgnoreCase(hotel.getId(), request.number())) {
            throw new BusinessRuleException("В этом отеле уже есть номер с таким номером");
        }
        Room room = new Room(request.number(), type, request.capacity(), request.pricePerNight());
        room.assignHotel(hotel);
        return toResponse(roomRepository.save(room));
    }

    public RoomResponse updateRoom(Long id, RoomRequest request) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Номер", id, "не найден"));
        Hotel hotel = hotelRepository.findById(request.hotelId())
                .orElseThrow(() -> new EntityNotFoundException("Отель", request.hotelId(), "не найден"));
        RoomType type = roomTypeRepository.findById(request.roomTypeId())
                .orElseThrow(() -> new EntityNotFoundException("Тип номера", request.roomTypeId(), "не найден"));
        if (roomRepository.existsByHotel_IdAndNumberIgnoreCaseAndIdNot(
                hotel.getId(), request.number(), id)) {
            throw new BusinessRuleException("В этом отеле уже есть номер с таким номером");
        }
        if (!bookingRepository.findByRoom_Id(id).isEmpty()) {
            throw new BusinessRuleException("Нельзя менять номер комнаты, у которой есть история бронирований");
        }
        room.updateDetails(request.number(), type, request.capacity(), request.pricePerNight());
        room.assignHotel(hotel);
        return toResponse(roomRepository.save(room));
    }

    public void deleteRoom(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Номер", id, "не найден"));
        // Историю бронирований не удаляем: иначе потеряем данные для статистики и защиты проекта.
        if (!bookingRepository.findByRoom_Id(id).isEmpty()) {
            throw new BusinessRuleException("Нельзя удалить номер, у которого есть история бронирований");
        }
        room.removeFromParentCollectionsBeforeDelete(); // Синхронизируем списки отеля и типа комнаты.
        roomRepository.delete(room);
    }

    private RoomResponse toResponse(Room room) {
        return new RoomResponse(room.getId(), room.getHotel().getId(), room.getHotel().getName(),
                room.getNumber(), room.getRoomType().getId(), room.getRoomType().getName(),
                room.getCapacity(), room.getPricePerNight());
    }
}
