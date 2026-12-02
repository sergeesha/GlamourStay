package com.ruzievaepifanova.glamourstay.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruzievaepifanova.glamourstay.model.dto.BookingRequest;
import com.ruzievaepifanova.glamourstay.model.dto.BookingResponse;
import com.ruzievaepifanova.glamourstay.model.dto.BookingStatisticsResponse;
import com.ruzievaepifanova.glamourstay.model.entity.BookingStatus;
import com.ruzievaepifanova.glamourstay.service.BookingService;

import java.time.LocalDate;
import java.util.List;

// REST Controller: GET читает данные, POST создаёт бронь или выполняет действие над её статусом.
@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Для создания брони используем 201 Created; остальные успешные чтения/изменения дают 200 OK.
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(201).body(bookingService.createBooking(request));
    }

    @GetMapping("/{id}")
    public BookingResponse getBooking(@PathVariable Long id) {
        return bookingService.getBooking(id);
    }

    @GetMapping
    public List<BookingResponse> findBookings(
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) BookingStatus status) {
        return bookingService.findBookings(clientId, hotelId, status);
    }

    @PostMapping("/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable Long id) {
        return bookingService.confirmBooking(id);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancelBooking(@PathVariable Long id) {
        return bookingService.cancelBooking(id);
    }

    @GetMapping("/statistics")
    public BookingStatisticsResponse statistics(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return bookingService.getStatistics(hotelId, from, to);
    }
}
