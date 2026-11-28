package com.freshsave.app.model;

import java.util.List;

/** Reponse du POST /api/v1/foods : { food, alertStatus, advice }. */
public class FoodResponse {
    private FoodItem food;
    private String alertStatus;
    private List<AdviceItem> advice;

    public FoodItem getFood() { return food; }
    public String getAlertStatus() { return alertStatus; }
    public List<AdviceItem> getAdvice() { return advice; }
}
