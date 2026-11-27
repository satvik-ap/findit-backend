package com.example.demo.service;

import com.example.demo.model.Claim;
import com.example.demo.model.Item;
import com.example.demo.model.User;
import com.example.demo.repository.ClaimRepository;
import com.example.demo.repository.ItemRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public ClaimService(ClaimRepository claimRepository, ItemRepository itemRepository, UserRepository userRepository) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    // Submit a new claim for an item with validation rules
    public Claim submitClaim(Long itemId, Long userId, String message) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found with id: " + itemId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        // Rule 1: Claims can only be submitted for 'Found' items
        if (!"Found".equalsIgnoreCase(item.getItemType())) {
            throw new IllegalArgumentException("Claims can only be submitted for 'Found' items.");
        }

        // Rule 2: Cannot claim an item that is already claimed or inactive
        if (!"Active".equalsIgnoreCase(item.getStatus())) {
            throw new IllegalStateException("Cannot claim an item that is already claimed or no longer active.");
        }

        // Rule 3: A student cannot submit a claim for an item they themselves reported
        if (item.getUser() != null && item.getUser().getUserId().equals(userId)) {
            throw new IllegalArgumentException("You cannot submit a claim for an item you reported.");
        }

        // Rule 4: Prevent duplicate claims by the same user on the same item
        if (claimRepository.existsByItem_ItemIdAndUser_UserId(itemId, userId)) {
            throw new IllegalStateException("You have already submitted a claim for this item.");
        }

        Claim claim = new Claim();
        claim.setItem(item);
        claim.setUser(user);
        claim.setMessage(message);
        claim.setClaimDate(LocalDate.now());
        claim.setClaimStatus("Pending");

        return claimRepository.save(claim);
    }

    // Submit a claim object directly with validation rules
    public Claim submitClaim(Claim claim, Long itemId, Long userId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found with id: " + itemId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        if (!"Found".equalsIgnoreCase(item.getItemType())) {
            throw new IllegalArgumentException("Claims can only be submitted for 'Found' items.");
        }

        if (!"Active".equalsIgnoreCase(item.getStatus())) {
            throw new IllegalStateException("Cannot claim an item that is already claimed or no longer active.");
        }

        if (item.getUser() != null && item.getUser().getUserId().equals(userId)) {
            throw new IllegalArgumentException("You cannot submit a claim for an item you reported.");
        }

        if (claimRepository.existsByItem_ItemIdAndUser_UserId(itemId, userId)) {
            throw new IllegalStateException("You have already submitted a claim for this item.");
        }

        claim.setItem(item);
        claim.setUser(user);
        if (claim.getClaimDate() == null) {
            claim.setClaimDate(LocalDate.now());
        }
        if (claim.getClaimStatus() == null || claim.getClaimStatus().trim().isEmpty()) {
            claim.setClaimStatus("Pending");
        }

        return claimRepository.save(claim);
    }

    // Retrieve all claims across the system (used by Admin)
    public List<Claim> getAllClaims() {
        return claimRepository.findAll();
    }

    // Retrieve a claim by its ID
    public Optional<Claim> getClaimById(Long claimId) {
        return claimRepository.findById(claimId);
    }

    // Retrieve all claims submitted by a specific user (Student views their claim history)
    public List<Claim> getClaimsByUserId(Long userId) {
        return claimRepository.findByUser_UserId(userId);
    }

    // Retrieve all claims received for a specific item (for review by owner or Admin)
    public List<Claim> getClaimsByItemId(Long itemId) {
        return claimRepository.findByItem_ItemId(itemId);
    }

    // Retrieve claims filtered by status (Pending, Approved, Rejected)
    public List<Claim> getClaimsByStatus(String claimStatus) {
        return claimRepository.findByClaimStatus(claimStatus);
    }

    // Verify and update claim status (Admin/Owner action)
    // If a claim is Approved, the associated Item's status is automatically updated to "Claimed"
    public Claim updateClaimStatus(Long claimId, String newStatus) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new RuntimeException("Claim not found with id: " + claimId));

        claim.setClaimStatus(newStatus);

        // If approved, automatically transition the related item to "Claimed"
        if ("Approved".equalsIgnoreCase(newStatus)) {
            Item item = claim.getItem();
            if (item != null) {
                item.setStatus("Claimed");
                itemRepository.save(item);
            }
        }

        return claimRepository.save(claim);
    }

    // Delete a claim by ID
    public void deleteClaim(Long claimId) {
        if (!claimRepository.existsById(claimId)) {
            throw new RuntimeException("Claim not found with id: " + claimId);
        }
        claimRepository.deleteById(claimId);
    }
}
