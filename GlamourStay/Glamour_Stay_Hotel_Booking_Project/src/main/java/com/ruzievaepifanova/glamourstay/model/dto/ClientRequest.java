package com.ruzievaepifanova.glamourstay.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ClientRequest(
        @NotBlank(message = "Введите имя клиента") String fullName,
        @NotBlank(message = "Введите email") @Email(message = "Введите корректный email") String email
) { }
