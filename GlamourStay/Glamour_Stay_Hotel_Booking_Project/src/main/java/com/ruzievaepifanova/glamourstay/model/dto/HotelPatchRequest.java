package com.ruzievaepifanova.glamourstay.model.dto;

// В PATCH можно передать только те поля, которые нужно изменить.
public record HotelPatchRequest(String name, String city, String address) { }
