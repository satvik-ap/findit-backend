package com.example.demo.controller;

import com.example.demo.dto.ItemRequest;
import com.example.demo.dto.ItemResponse;
import com.example.demo.model.Item;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.ItemService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/items")
@CrossOrigin(origins = "*")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    /**
     * Create a new lost or found item report.
     * Uses the authenticated user's identity from JWT rather than trusting client-supplied userId.
     * POST /api/items
     */
    @PostMapping
    public ResponseEntity<?> createItem(@RequestBody ItemRequest request,
                                        @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Item title is required."));
        }
        if (request.getItemType() == null || request.getItemType().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Item type ('Lost' or 'Found') is required."));
        }

        try {
            Item item = new Item();
            item.setTitle(request.getTitle().trim());
            item.setDescription(request.getDescription());
            item.setCategory(request.getCategory());
            item.setItemType(request.getItemType().trim());
            item.setImage(request.getImage());
            item.setDate(request.getDate());
            item.setStatus(request.getStatus() != null ? request.getStatus().trim() : "Active");

            // Requirement 9: Always associate with the authenticated user ID from token
            Long authenticatedUserId = userDetails.getUserId();
            Item created = itemService.createItem(item, authenticatedUserId);
            return ResponseEntity.status(HttpStatus.CREATED).body(ItemResponse.fromEntity(created));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Retrieve all active items (or optionally filtered by status).
     * GET /api/items
     */
    @GetMapping
    public ResponseEntity<List<ItemResponse>> getAllItems(@RequestParam(required = false) String status) {
        List<Item> items = (status != null && !status.trim().isEmpty())
                ? itemService.getItemsByStatus(status)
                : itemService.getAllItems();

        List<ItemResponse> response = items.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve a single item by its ID.
     * GET /api/items/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getItemById(@PathVariable Long id) {
        return itemService.getItemById(id)
                .<ResponseEntity<?>>map(item -> ResponseEntity.ok(ItemResponse.fromEntity(item)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Item not found with id: " + id)));
    }

    /**
     * Search items by keyword in title.
     * GET /api/items/search?keyword=
     */
    @GetMapping("/search")
    public ResponseEntity<List<ItemResponse>> searchItems(@RequestParam(defaultValue = "") String keyword) {
        List<Item> results = itemService.searchItemsByTitle(keyword.trim());
        List<ItemResponse> response = results.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Filter items by item type ("Lost" or "Found").
     * GET /api/items/type/{type}
     */
    @GetMapping("/type/{type}")
    public ResponseEntity<List<ItemResponse>> getItemsByType(@PathVariable String type) {
        List<Item> items = itemService.getItemsByType(type);
        List<ItemResponse> response = items.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve a user's own reported items.
     * Requirement 10: Students can view only their own item reports.
     * GET /api/items/my/{userId}
     */
    @GetMapping("/my/{userId}")
    public ResponseEntity<?> getMyItems(@PathVariable Long userId,
                                        @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean isAdmin = "Admin".equalsIgnoreCase(userDetails.getRole());
        if (!userDetails.getUserId().equals(userId) && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Access denied: You can only view your own items."));
        }

        List<Item> items = itemService.getItemsByUserId(userId);
        List<ItemResponse> response = items.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Convenience endpoint for retrieving the authenticated user's own reported items.
     * GET /api/items/my
     */
    @GetMapping("/my")
    public ResponseEntity<List<ItemResponse>> getAuthenticatedUserItems(@AuthenticationPrincipal CustomUserDetails userDetails) {
        List<Item> items = itemService.getItemsByUserId(userDetails.getUserId());
        List<ItemResponse> response = items.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Update an item.
     * Requirement 10: Students can edit only their own item reports.
     * PUT /api/items/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateItem(@PathVariable Long id,
                                        @RequestBody ItemRequest request,
                                        @AuthenticationPrincipal CustomUserDetails userDetails) {
        var existingOpt = itemService.getItemById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Item not found with id: " + id));
        }

        Item existing = existingOpt.get();
        boolean isAdmin = "Admin".equalsIgnoreCase(userDetails.getRole());

        // Enforce ownership: only the owner or an admin can modify this item
        if (existing.getUser() != null && !existing.getUser().getUserId().equals(userDetails.getUserId()) && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden: You are not authorized to modify another user's report."));
        }

        Item updateData = new Item();
        updateData.setTitle(request.getTitle());
        updateData.setDescription(request.getDescription());
        updateData.setCategory(request.getCategory());
        updateData.setItemType(request.getItemType());
        updateData.setImage(request.getImage());
        updateData.setDate(request.getDate());
        updateData.setStatus(request.getStatus());

        Item updated = itemService.updateItem(id, updateData);
        return ResponseEntity.ok(ItemResponse.fromEntity(updated));
    }

    /**
     * Close or delete an item report.
     * Requirement 10: Students can close/delete only their own item reports.
     * DELETE /api/items/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails userDetails) {
        var existingOpt = itemService.getItemById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Item not found with id: " + id));
        }

        Item existing = existingOpt.get();
        boolean isAdmin = "Admin".equalsIgnoreCase(userDetails.getRole());

        // Enforce ownership: only the owner or an admin can delete this item
        if (existing.getUser() != null && !existing.getUser().getUserId().equals(userDetails.getUserId()) && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden: You cannot delete another user's report."));
        }

        itemService.deleteItem(id);
        return ResponseEntity.ok(Map.of("message", "Item report deleted successfully."));
    }
}
