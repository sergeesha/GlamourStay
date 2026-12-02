package com.ruzievaepifanova.glamourstay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.ruzievaepifanova.glamourstay.model.entity.Booking;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByRoom_Id(Long roomId);
}
