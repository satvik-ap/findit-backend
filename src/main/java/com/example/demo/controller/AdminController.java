package com.example.demo.controller;

import com.example.demo.dto.ClaimResponse;
import com.example.demo.dto.ClaimStatusUpdateRequest;
import com.example.demo.dto.ItemResponse;
import com.example.demo.model.Claim;
import com.example.demo.model.Item;
import com.example.demo.service.ClaimService;
import com.example.demo.service.ItemService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller dedicated strictly to Administrator operations.
 * Protected with ROLE_ADMIN requirement. Unauthenticated requests receive 401;
 * authenticated non-admin users (Students) receive 403 Forbidden.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@CrossOrigin(origins = "*")
public class AdminController {

    private final ItemService itemService;
    private final ClaimService claimService;

    public AdminController(ItemService itemService, ClaimService claimService) {
        this.itemService = itemService;
        this.claimService = claimService;
    }

    /**
     * View all item reports across campus (both Active and Claimed).
     * Requirement 12: Only Admin users can view all item reports.
     * GET /api/admin/items
     */
    @GetMapping("/items")
    public ResponseEntity<List<ItemResponse>> getAllItems() {
        List<Item> items = itemService.getAllItems();
        List<ItemResponse> response = items.stream()
                .map(ItemResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * View all submitted claims across campus (can optionally filter by ?status=Pending).
     * Requirement 12: Only Admin users can view all claims.
     * GET /api/admin/claims
     */
    @GetMapping("/claims")
    public ResponseEntity<List<ClaimResponse>> getAllClaims(@RequestParam(required = false) String status) {
        List<Claim> claims = (status != null && !status.trim().isEmpty())
                ? claimService.getClaimsByStatus(status.trim())
                : claimService.getAllClaims();

        List<ClaimResponse> response = claims.stream()
                .map(ClaimResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Approve or reject a claim.
     * Requirement 12: Only Admin users can approve or reject claims.
     * Note: Approving a claim automatically transitions the related Item status to "Claimed".
     * PUT /api/admin/claims/{claimId}
     */
    @PutMapping("/claims/{claimId}")
    public ResponseEntity<?> updateClaimStatus(@PathVariable Long claimId, @RequestBody ClaimStatusUpdateRequest request) {
        if (request.getStatus() == null || request.getStatus().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Status is required ('Approved' or 'Rejected')."));
        }

        String status = request.getStatus().trim();
        if (!"Approved".equalsIgnoreCase(status) && !"Rejected".equalsIgnoreCase(status) && !"Pending".equalsIgnoreCase(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Status must be 'Approved', 'Rejected', or 'Pending'."));
        }

        try {
            Claim updated = claimService.updateClaimStatus(claimId, status);
            return ResponseEntity.ok(ClaimResponse.fromEntity(updated));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
