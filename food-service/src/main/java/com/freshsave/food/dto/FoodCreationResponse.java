package com.freshsave.food.dto;

import java.util.List;

public record FoodCreationResponse(
        FoodResponse food,
        String alertStatus,
        List<AdviceResponse> advice
) {
}
