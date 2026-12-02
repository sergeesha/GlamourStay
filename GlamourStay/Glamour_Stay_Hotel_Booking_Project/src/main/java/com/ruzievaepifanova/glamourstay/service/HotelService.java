package com.ruzievaepifanova.glamourstay.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruzievaepifanova.glamourstay.exception.BusinessRuleException;
import com.ruzievaepifanova.glamourstay.exception.EntityNotFoundException;
import com.ruzievaepifanova.glamourstay.model.dto.HotelPatchRequest;
import com.ruzievaepifanova.glamourstay.model.dto.HotelRequest;
import com.ruzievaepifanova.glamourstay.model.dto.HotelResponse;
import com.ruzievaepifanova.glamourstay.model.entity.Hotel;
import com.ruzievaepifanova.glamourstay.model.entity.Room;
import com.ruzievaepifanova.glamourstay.repository.HotelRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomRepository;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class HotelService {
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;

    public HotelService(HotelRepository hotelRepository, RoomRepository roomRepository) {
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    // получение, фильтрация и сортировка списка отелей 
    public List<HotelResponse> findHotels(String city, String name) {
        // Stream API: фильтруем по городу/названию и сортируем отели по имени.
        // Stream-пайплайн: filter отбирает, sorted упорядочивает, map превращает сущность в DTO, toList собирает результат.
        return hotelRepository.findAll().stream()
                .filter(hotel -> containsIgnoreCase(hotel.getCity(), city))
                .filter(hotel -> containsIgnoreCase(hotel.getName(), name))
                .sorted(Comparator.comparing(Hotel::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public HotelResponse getHotel(Long id) {
        return toResponse(getEntity(id));
    }
    //создание нового отеля
    public HotelResponse createHotel(HotelRequest request) {
        Hotel hotel = new Hotel(request.name(), request.city(), request.address());
        return toResponse(hotelRepository.save(hotel));
    }
    //полное обновление данных отеля
    public HotelResponse updateHotel(Long id, HotelRequest request) {
        Hotel hotel = getEntity(id);
        hotel.updateDetails(request.name(), request.city(), request.address());
        return toResponse(hotelRepository.save(hotel));
    }
    //частичное изменение информации об отеле
    public HotelResponse patchHotel(Long id, HotelPatchRequest request) {
        Hotel hotel = getEntity(id);
        // PATCH меняет только переданные поля, остальные значения остаются прежними.
        String name = request.name() == null ? hotel.getName() : request.name();
        String city = request.city() == null ? hotel.getCity() : request.city();
        String address = request.address() == null ? hotel.getAddress() : request.address();
        hotel.updateDetails(name, city, address);
        return toResponse(hotelRepository.save(hotel));
    }
    //удаление отеля с проверкой связанных номеров
    public void deleteHotel(Long id) {
        Hotel hotel = getEntity(id);
        if (!roomRepository.findByHotel_Id(id).isEmpty()) {
            throw new BusinessRuleException("Сначала удалите номера этого отеля");
        }
        hotelRepository.delete(hotel);
    }

    private Hotel getEntity(Long id) {
        return hotelRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Отель", id, "не найден"));
    }
    //Преобразование сущности Hotel в DTO
    private HotelResponse toResponse(Hotel hotel) {
        List<Room> rooms = roomRepository.findByHotel_Id(hotel.getId());
        //поиск минимальной цены
        BigDecimal fromPrice = rooms.stream()
                .map(Room::getPricePerNight)
                .min(BigDecimal::compareTo)
                .orElse(null);
        return new HotelResponse(hotel.getId(), hotel.getName(), hotel.getCity(), hotel.getAddress(),
                rooms.size(), fromPrice);
    }
    //Проверка содержания текста на нужное слово или часть слова без учета регистра
    private boolean containsIgnoreCase(String value, String filter) {
        return filter == null || filter.isBlank()
                || value.toLowerCase(Locale.ROOT).contains(filter.trim().toLowerCase(Locale.ROOT));
    }
}
