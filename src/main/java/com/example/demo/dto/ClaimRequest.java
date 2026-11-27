package com.example.demo.dto;

public class ClaimRequest {
    private Long itemId;
    private Long userId;
    private String message;

    public ClaimRequest() {
    }

    public ClaimRequest(Long itemId, Long userId, String message) {
        this.itemId = itemId;
        this.userId = userId;
        this.message = message;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
