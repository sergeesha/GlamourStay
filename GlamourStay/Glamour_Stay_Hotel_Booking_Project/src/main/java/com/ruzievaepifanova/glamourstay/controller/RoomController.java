package com.ruzievaepifanova.glamourstay.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruzievaepifanova.glamourstay.model.dto.RoomRequest;
import com.ruzievaepifanova.glamourstay.model.dto.RoomResponse;
import com.ruzievaepifanova.glamourstay.service.RoomService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/available")
    public List<RoomResponse> findAvailableRooms(
            @RequestParam(required = false) Long hotelId,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut,
            @RequestParam int guestCount) {
        return roomService.findAvailableRooms(hotelId, checkIn, checkOut, guestCount);
    }

    @GetMapping("/available/cheapest")
    public RoomResponse findCheapestAvailableRoom(
            @RequestParam(required = false) Long hotelId,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut,
            @RequestParam int guestCount) {
        return roomService.findCheapestAvailableRoom(hotelId, checkIn, checkOut, guestCount);
    }

    @PutMapping("/{id}")
    public RoomResponse updateRoom(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.updateRoom(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }
}
