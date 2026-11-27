package com.freshsave.food.dto;

public record AlertResponse(
        Long id,
        Long foodId,
        String foodName,
        String message,
        String alertDate,
        String expirationDate,
        String status,
        String createdAt
) {
}
