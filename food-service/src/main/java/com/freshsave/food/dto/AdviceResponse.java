package com.freshsave.food.dto;

public record AdviceResponse(
        Long id,
        String foodCategory,
        String title,
        String description
) {
}
