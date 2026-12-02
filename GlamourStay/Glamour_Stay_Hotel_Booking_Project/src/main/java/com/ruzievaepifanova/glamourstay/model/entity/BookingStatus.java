package com.ruzievaepifanova.glamourstay.model.entity;

// Возможные состояния бронирования. Строка в БД будет понятной человеку.
public enum BookingStatus {
    CREATED,
    CONFIRMED,
    COMPLETED,
    CANCELLED
}
