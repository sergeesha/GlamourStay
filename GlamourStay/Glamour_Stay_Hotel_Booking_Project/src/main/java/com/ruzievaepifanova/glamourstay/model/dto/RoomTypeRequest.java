package com.ruzievaepifanova.glamourstay.model.dto;

import jakarta.validation.constraints.NotBlank;

public record RoomTypeRequest(
        @NotBlank(message = "Введите название типа номера") String name,
        String description
) { }
