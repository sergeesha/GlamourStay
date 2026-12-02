package com.ruzievaepifanova.glamourstay.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruzievaepifanova.glamourstay.exception.BusinessRuleException;
import com.ruzievaepifanova.glamourstay.model.dto.RoomTypeRequest;
import com.ruzievaepifanova.glamourstay.model.dto.RoomTypeResponse;
import com.ruzievaepifanova.glamourstay.model.entity.RoomType;
import com.ruzievaepifanova.glamourstay.repository.RoomTypeRepository;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class RoomTypeService {
    private final RoomTypeRepository roomTypeRepository;

    public RoomTypeService(RoomTypeRepository roomTypeRepository) {
        this.roomTypeRepository = roomTypeRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomTypeResponse> findAll() {
        return roomTypeRepository.findAll().stream()
                .sorted(Comparator.comparing(RoomType::getName))
                .map(this::toResponse)
                .toList();
    }

    public RoomTypeResponse create(RoomTypeRequest request) {
        if (roomTypeRepository.findByNameIgnoreCase(request.name()).isPresent()) {
            throw new BusinessRuleException("Такой тип номера уже существует");
        }
        return toResponse(roomTypeRepository.save(new RoomType(request.name(), request.description())));
    }

    private RoomTypeResponse toResponse(RoomType type) {
        return new RoomTypeResponse(type.getId(), type.getName(), type.getDescription());
    }
}
