package com.ruzievaepifanova.glamourstay.model.dto;

import jakarta.validation.constraints.NotBlank;

public record HotelRequest(
        @NotBlank(message = "Введите название отеля") String name,
        @NotBlank(message = "Введите город") String city,
        @NotBlank(message = "Введите адрес") String address
) { }
