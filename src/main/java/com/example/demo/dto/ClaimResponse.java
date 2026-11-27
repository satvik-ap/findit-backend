package com.example.demo.dto;

import com.example.demo.model.Claim;
import java.time.LocalDate;

public class ClaimResponse {
    private Long claimId;
    private Long itemId;
    private String itemTitle;
    private Long userId;
    private String userName;
    private LocalDate claimDate;
    private String message;
    private String claimStatus;

    public ClaimResponse() {
    }

    public ClaimResponse(Long claimId, Long itemId, String itemTitle, Long userId, String userName, LocalDate claimDate, String message, String claimStatus) {
        this.claimId = claimId;
        this.itemId = itemId;
        this.itemTitle = itemTitle;
        this.userId = userId;
        this.userName = userName;
        this.claimDate = claimDate;
        this.message = message;
        this.claimStatus = claimStatus;
    }

    public static ClaimResponse fromEntity(Claim claim) {
        if (claim == null) return null;
        Long itId = claim.getItem() != null ? claim.getItem().getItemId() : null;
        String itTitle = claim.getItem() != null ? claim.getItem().getTitle() : null;
        Long uId = claim.getUser() != null ? claim.getUser().getUserId() : null;
        String uName = claim.getUser() != null ? claim.getUser().getName() : null;

        return new ClaimResponse(
                claim.getClaimId(),
                itId,
                itTitle,
                uId,
                uName,
                claim.getClaimDate(),
                claim.getMessage(),
                claim.getClaimStatus()
        );
    }

    public Long getClaimId() {
        return claimId;
    }

    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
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

    public LocalDate getClaimDate() {
        return claimDate;
    }

    public void setClaimDate(LocalDate claimDate) {
        this.claimDate = claimDate;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getClaimStatus() {
        return claimStatus;
    }

    public void setClaimStatus(String claimStatus) {
        this.claimStatus = claimStatus;
    }
}
