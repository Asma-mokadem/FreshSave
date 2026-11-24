package com.freshsave.food.dto;

import com.freshsave.food.entity.Food;
import com.freshsave.food.entity.FoodCategory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record FoodResponse(
        Long id,
        String name,
        FoodCategory category,
        int quantity,
        LocalDate expirationDate,
        long daysRemaining,
        boolean alertSyncPending,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static FoodResponse from(Food food) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), food.getExpirationDate());
        return new FoodResponse(
                food.getId(),
                food.getName(),
                food.getCategory(),
                food.getQuantity(),
                food.getExpirationDate(),
                days,
                food.isAlertSyncPending(),
                food.getCreatedAt(),
                food.getUpdatedAt()
        );
    }
}
