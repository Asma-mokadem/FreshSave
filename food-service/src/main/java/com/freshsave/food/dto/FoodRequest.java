package com.freshsave.food.dto;

import com.freshsave.food.entity.FoodCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record FoodRequest(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caracteres")
        String name,

        @NotNull(message = "La categorie est obligatoire")
        FoodCategory category,

        @NotNull(message = "La quantite est obligatoire")
        @Positive(message = "La quantite doit etre strictement superieure a 0")
        Integer quantity,

        @NotNull(message = "La date d'expiration est obligatoire (format YYYY-MM-DD)")
        LocalDate expirationDate
) {
}
