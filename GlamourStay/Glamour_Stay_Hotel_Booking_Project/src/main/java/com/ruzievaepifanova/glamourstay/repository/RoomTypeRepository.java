package com.ruzievaepifanova.glamourstay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.ruzievaepifanova.glamourstay.model.entity.RoomType;

import java.util.Optional;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    Optional<RoomType> findByNameIgnoreCase(String name);
}
