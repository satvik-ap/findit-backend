package com.example.demo.dto;

public class ClaimStatusUpdateRequest {
    private String status; // "Approved" or "Rejected"

    public ClaimStatusUpdateRequest() {
    }

    public ClaimStatusUpdateRequest(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
