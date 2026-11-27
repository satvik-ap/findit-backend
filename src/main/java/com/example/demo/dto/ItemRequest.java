package com.example.demo.dto;

import java.time.LocalDate;

public class ItemRequest {
    private String title;
    private String description;
    private String category;
    private String itemType; // "Lost" or "Found"
    private String image;
    private LocalDate date;
    private String status;   // "Active" or "Claimed"
    private Long userId;     // Reporting user ID

    public ItemRequest() {
    }

    public ItemRequest(String title, String description, String category, String itemType, String image, LocalDate date, String status, Long userId) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.itemType = itemType;
        this.image = image;
        this.date = date;
        this.status = status;
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
