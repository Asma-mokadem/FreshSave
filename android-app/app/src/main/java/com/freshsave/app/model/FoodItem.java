package com.freshsave.app.model;

public class FoodItem {
    private long id;
    private String name;
    private String category;
    private int quantity;
    private String expirationDate;
    private long daysRemaining;
    private boolean alertSyncPending;

    public long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public String getExpirationDate() { return expirationDate; }
    public long getDaysRemaining() { return daysRemaining; }
    public boolean isAlertSyncPending() { return alertSyncPending; }
}
