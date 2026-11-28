package com.freshsave.app.model;

public class AlertItem {
    private long id;
    private long foodId;
    private String foodName;
    private String message;
    private String alertDate;
    private String expirationDate;
    private String status;
    private String createdAt;

    public long getId() { return id; }
    public long getFoodId() { return foodId; }
    public String getFoodName() { return foodName; }
    public String getMessage() { return message; }
    public String getAlertDate() { return alertDate; }
    public String getExpirationDate() { return expirationDate; }
    public String getStatus() { return status; }
    public String getCreatedAt() { return createdAt; }
}
