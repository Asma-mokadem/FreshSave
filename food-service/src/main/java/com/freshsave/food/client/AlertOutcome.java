package com.freshsave.food.client;

import com.freshsave.food.dto.AlertResponse;

public record AlertOutcome(String status, AlertResponse alert) {

    public static final String CREATED = "CREATED";
    public static final String DUPLICATE_PREVENTED = "DUPLICATE_PREVENTED";
    public static final String RETRY_SCHEDULED = "RETRY_SCHEDULED";
}
