package com.example.demo.dto;

import com.example.demo.model.Item;
import java.time.LocalDate;

public class ItemResponse {
    private Long itemId;
    private String title;
    private String description;
    private String category;
    private String itemType;
    private String image;
    private LocalDate date;
    private String status;
    private Long userId;
    private String userName;

    public ItemResponse() {
    }

    public ItemResponse(Long itemId, String title, String description, String category, String itemType, String image, LocalDate date, String status, Long userId, String userName) {
        this.itemId = itemId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.itemType = itemType;
        this.image = image;
        this.date = date;
        this.status = status;
        this.userId = userId;
        this.userName = userName;
    }

    public static ItemResponse fromEntity(Item item) {
        if (item == null) return null;
        Long uid = item.getUser() != null ? item.getUser().getUserId() : null;
        String uName = item.getUser() != null ? item.getUser().getName() : null;
        return new ItemResponse(
                item.getItemId(),
                item.getTitle(),
                item.getDescription(),
                item.getCategory(),
                item.getItemType(),
                item.getImage(),
                item.getDate(),
                item.getStatus(),
                uid,
                uName
        );
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }
}
