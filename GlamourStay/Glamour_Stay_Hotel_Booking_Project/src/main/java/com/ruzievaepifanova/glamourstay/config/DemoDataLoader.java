package com.ruzievaepifanova.glamourstay.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.ruzievaepifanova.glamourstay.model.entity.Client;
import com.ruzievaepifanova.glamourstay.model.entity.Hotel;
import com.ruzievaepifanova.glamourstay.model.entity.Room;
import com.ruzievaepifanova.glamourstay.model.entity.RoomType;
import com.ruzievaepifanova.glamourstay.repository.ClientRepository;
import com.ruzievaepifanova.glamourstay.repository.HotelRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomRepository;
import com.ruzievaepifanova.glamourstay.repository.RoomTypeRepository;

import java.math.BigDecimal;

@Configuration
public class DemoDataLoader {

    @Bean
    CommandLineRunner addDemoData(HotelRepository hotelRepository,
                                  RoomTypeRepository roomTypeRepository,
                                  RoomRepository roomRepository,
                                  ClientRepository clientRepository) {
        return args -> {
            RoomType standard = findOrCreateType(roomTypeRepository, "Стандарт", "Уютный номер на двоих");
            RoomType deluxe = findOrCreateType(roomTypeRepository, "Делюкс", "Больше пространства и света");
            RoomType family = findOrCreateType(roomTypeRepository, "Семейный", "Для поездки всей семьёй");

            if (clientRepository.count() == 0) {
                clientRepository.save(new Client("Анна Смирнова", "anna@example.com"));
                clientRepository.save(new Client("Марк Волков", "mark@example.com"));
                clientRepository.save(new Client("Елена Орлова", "elena@example.com"));
            }

            // Демо-данные добавляются один раз: повторный запуск не создаёт копии отелей.
            if (hotelRepository.count() == 0) {
                Hotel rosewood = hotelRepository.save(new Hotel(
                        "Rosewood Stay", "Санкт-Петербург", "Невский проспект, 18"));
                Hotel velvet = hotelRepository.save(new Hotel(
                        "Velvet House", "Москва", "Большая Никитская, 12"));
                Hotel petal = hotelRepository.save(new Hotel(
                        "Petal Boutique", "Казань", "Улица Баумана, 7"));

                saveRoom(roomRepository, rosewood, standard, "101", 2, "4200.00");
                saveRoom(roomRepository, rosewood, deluxe, "204", 2, "6900.00");
                saveRoom(roomRepository, rosewood, family, "305", 4, "8900.00");

                saveRoom(roomRepository, velvet, standard, "12", 2, "5100.00");
                saveRoom(roomRepository, velvet, deluxe, "24", 3, "7600.00");
                saveRoom(roomRepository, velvet, family, "31", 4, "9800.00");

                saveRoom(roomRepository, petal, standard, "7", 2, "3600.00");
                saveRoom(roomRepository, petal, deluxe, "15", 2, "5400.00");
                saveRoom(roomRepository, petal, family, "23", 4, "7200.00");
            }
        };
    }

    private RoomType findOrCreateType(RoomTypeRepository repository, String name, String description) {
        return repository.findByNameIgnoreCase(name)
                .orElseGet(() -> repository.save(new RoomType(name, description)));
    }

    private void saveRoom(RoomRepository repository, Hotel hotel, RoomType type,
                          String number, int capacity, String price) {
        Room room = new Room(number, type, capacity, new BigDecimal(price));
        room.assignHotel(hotel);
        repository.save(room);
    }
}
