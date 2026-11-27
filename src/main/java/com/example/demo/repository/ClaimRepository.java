package com.example.demo.repository;

import com.example.demo.model.Claim;
import com.example.demo.model.Item;
import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, Long> {

    // Find all claims submitted by a specific User
    List<Claim> findByUser(User user);

    // Find all claims submitted by a specific User ID
    List<Claim> findByUser_UserId(Long userId);

    // Find all claims received for a specific Item
    List<Claim> findByItem(Item item);

    // Find all claims received for a specific Item ID
    List<Claim> findByItem_ItemId(Long itemId);

    // Find all claims by their status (Pending, Approved, Rejected)
    List<Claim> findByClaimStatus(String claimStatus);

    // Check if a user has already submitted a claim for a particular item
    boolean existsByItem_ItemIdAndUser_UserId(Long itemId, Long userId);
}
