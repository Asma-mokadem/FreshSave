package com.freshsave.app.model;

public class FoodRequest {
    private final String name;
    private final String category;
    private final int quantity;
    private final String expirationDate;

    public FoodRequest(String name, String category, int quantity, String expirationDate) {
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.expirationDate = expirationDate;
    }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public String getExpirationDate() { return expirationDate; }
}
