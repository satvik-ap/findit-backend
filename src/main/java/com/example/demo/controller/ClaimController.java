package com.example.demo.controller;

import com.example.demo.dto.ClaimRequest;
import com.example.demo.dto.ClaimResponse;
import com.example.demo.model.Claim;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.ClaimService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/claims")
@CrossOrigin(origins = "*")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /**
     * Submit a new claim for an item.
     * Uses the authenticated user's identity from JWT rather than trusting client-supplied userId.
     * POST /api/claims
     */
    @PostMapping
    public ResponseEntity<?> submitClaim(@RequestBody ClaimRequest request,
                                         @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (request.getItemId() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Item ID is required."));
        }
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Claim message/description of proof is required."));
        }

        try {
            // Requirement 9: Use authenticated user's identity from JWT token
            Long authenticatedUserId = userDetails.getUserId();
            Claim created = claimService.submitClaim(request.getItemId(), authenticatedUserId, request.getMessage().trim());
            return ResponseEntity.status(HttpStatus.CREATED).body(ClaimResponse.fromEntity(created));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Retrieve all claims submitted by a specific user.
     * Requirement 11: Students can view only their own claims.
     * GET /api/claims/my/{userId}
     */
    @GetMapping("/my/{userId}")
    public ResponseEntity<?> getMyClaims(@PathVariable Long userId,
                                         @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean isAdmin = "Admin".equalsIgnoreCase(userDetails.getRole());
        if (!userDetails.getUserId().equals(userId) && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Access denied: You can only view your own claims."));
        }

        List<Claim> claims = claimService.getClaimsByUserId(userId);
        List<ClaimResponse> response = claims.stream()
                .map(ClaimResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Convenience endpoint to retrieve all claims for the currently authenticated user.
     * GET /api/claims/my
     */
    @GetMapping("/my")
    public ResponseEntity<List<ClaimResponse>> getAuthenticatedUserClaims(@AuthenticationPrincipal CustomUserDetails userDetails) {
        List<Claim> claims = claimService.getClaimsByUserId(userDetails.getUserId());
        List<ClaimResponse> response = claims.stream()
                .map(ClaimResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve all claims submitted against a specific item.
     * Requirement 12: Only Admin users can view all claims, including claims for a particular item.
     * GET /api/claims/item/{itemId}
     */
    @GetMapping("/item/{itemId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getClaimsForItem(@PathVariable Long itemId,
                                              @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean isAdmin = "Admin".equalsIgnoreCase(userDetails.getRole());
        if (!isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Access denied: Only Administrators can view claims for a specific item."));
        }

        List<Claim> claims = claimService.getClaimsByItemId(itemId);
        List<ClaimResponse> response = claims.stream()
                .map(ClaimResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }
}
