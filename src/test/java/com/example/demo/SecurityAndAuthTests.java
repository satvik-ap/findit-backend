package com.example.demo;

import com.example.demo.dto.ItemRequest;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class SecurityAndAuthTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.example.demo.repository.ItemRepository itemRepository;

    @Autowired
    private com.example.demo.repository.ClaimRepository claimRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @org.junit.jupiter.api.BeforeEach
    void cleanDatabase() {
        claimRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.findAll().forEach(user -> {
            if (!"admin@findit.campus.edu".equalsIgnoreCase(user.getEmail())) {
                userRepository.delete(user);
            }
        });
    }

    @Test
    @DisplayName("1. Public registration creates Student and hashes password with BCrypt")
    void testRegistrationAndBcryptHashing() throws Exception {
        RegisterRequest req = new RegisterRequest("Alice Student", "alice@test.edu", "AlicePass123", "Admin");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        User saved = userRepository.findByEmail("alice@test.edu").orElseThrow();
        // Role must be forced to Student even if Admin was requested
        assertEquals("Student", saved.getRole());
        // Password must be BCrypt hashed (starts with $2a$ or $2b$)
        assertTrue(saved.getPassword().startsWith("$2"));
        assertTrue(passwordEncoder.matches("AlicePass123", saved.getPassword()));
    }

    @Test
    @DisplayName("2. Student login returns JWT token and basic profile")
    void testLoginAndJwtGeneration() throws Exception {
        RegisterRequest reg = new RegisterRequest("Bob Student", "bob@test.edu", "BobPass123", "Student");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        LoginRequest login = new LoginRequest("bob@test.edu", "BobPass123");
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertTrue(json.has("token"));
        assertNotNull(json.get("token").asText());
        assertEquals("bob@test.edu", json.get("email").asText());
        assertEquals("Student", json.get("role").asText());
    }

    @Test
    @DisplayName("3. HTTP 401 when accessing protected endpoints without token")
    void testUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Lost Key\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("4. HTTP 401 when token is invalid or corrupted")
    void testUnauthorizedWithInvalidToken() throws Exception {
        mockMvc.perform(get("/api/items/my")
                        .header("Authorization", "Bearer invalid.corrupted.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("5. Student receives HTTP 403 when attempting Admin-only endpoint")
    void testStudentForbiddenOnAdminEndpoints() throws Exception {
        // Register and login student
        RegisterRequest reg = new RegisterRequest("Charlie", "charlie@test.edu", "Pass12345", "Student");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        String studentToken = obtainToken("charlie@test.edu", "Pass12345");

        // Attempting /api/admin/items
        mockMvc.perform(get("/api/admin/items")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Attempting /api/admin/claims
        mockMvc.perform(get("/api/admin/claims")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("6. Admin user can successfully access Admin endpoints")
    void testAdminAccessAllowed() throws Exception {
        // Admin account was initialized by AdminInitializer
        String adminToken = obtainToken("admin@findit.campus.edu", "Admin@12345");

        mockMvc.perform(get("/api/admin/items")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/claims")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("7. Student cannot edit or delete another student's item")
    void testStudentCannotModifyOthersItem() throws Exception {
        // User 1
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Owner1", "owner1@test.edu", "pass123", "Student"))));
        String token1 = obtainToken("owner1@test.edu", "pass123");

        // Owner 1 posts item
        ItemRequest itemReq = new ItemRequest("Owner1 Phone", "Black phone", "Electronics", "Lost", null, null, "Active", null);
        MvcResult postRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("itemId").asLong();

        // User 2
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Hacker", "hacker@test.edu", "pass123", "Student"))));
        String token2 = obtainToken("hacker@test.edu", "pass123");

        // User 2 tries to update Owner 1's item -> 403 Forbidden
        ItemRequest updateReq = new ItemRequest("Modified Title", "Desc", "Electronics", "Lost", null, null, "Active", null);
        mockMvc.perform(put("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + token2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden());

        // User 2 tries to delete Owner 1's item -> 403 Forbidden
        mockMvc.perform(delete("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + token2))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("8. Student cannot view another student's claims")
    void testStudentCannotViewOthersClaims() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Victim", "victim@test.edu", "pass123", "Student"))));
        User victim = userRepository.findByEmail("victim@test.edu").orElseThrow();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Snooper", "snooper@test.edu", "pass123", "Student"))));
        String snooperToken = obtainToken("snooper@test.edu", "pass123");

        // Snooper tries to view Victim's claims by passing victim's ID -> 403 Forbidden
        mockMvc.perform(get("/api/claims/my/" + victim.getUserId())
                        .header("Authorization", "Bearer " + snooperToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("9. Student submits claim for Found item, and duplicate claim is prevented")
    void testClaimSubmissionAndDuplicatePrevention() throws Exception {
        // Finder reports Found item
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Finder", "finder@test.edu", "pass123", "Student"))));
        String finderToken = obtainToken("finder@test.edu", "pass123");

        ItemRequest itemReq = new ItemRequest("Found Calculator", "TI-84 in Lab", "Electronics", "Found", null, null, "Active", null);
        MvcResult postRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + finderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("itemId").asLong();

        // Claimant registers and submits claim
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Claimant", "claimant@test.edu", "pass123", "Student"))));
        String claimantToken = obtainToken("claimant@test.edu", "pass123");

        var claimReq = new com.example.demo.dto.ClaimRequest(itemId, null, "Has my initials on the back");
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isCreated());

        // Duplicate claim by the same user on the same item -> 409 Conflict
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("10. Student cannot submit a claim for an item they themselves reported")
    void testCannotClaimOwnReportedItem() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("SelfClaimer", "self@test.edu", "pass123", "Student"))));
        String token = obtainToken("self@test.edu", "pass123");

        ItemRequest itemReq = new ItemRequest("Found Umbrella", "Black umbrella", "Accessories", "Found", null, null, "Active", null);
        MvcResult postRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("itemId").asLong();

        var claimReq = new com.example.demo.dto.ClaimRequest(itemId, null, "Claiming my own found item");
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("11. Claims can only be submitted for 'Found' items, not 'Lost' items")
    void testCannotClaimLostItem() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Poster", "poster@test.edu", "pass123", "Student"))));
        String posterToken = obtainToken("poster@test.edu", "pass123");

        // Report a Lost item
        ItemRequest itemReq = new ItemRequest("Lost Watch", "Silver watch", "Accessories", "Lost", null, null, "Active", null);
        MvcResult postRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + posterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("itemId").asLong();

        // Another student attempts to claim a "Lost" report
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Other", "other@test.edu", "pass123", "Student"))));
        String otherToken = obtainToken("other@test.edu", "pass123");

        var claimReq = new com.example.demo.dto.ClaimRequest(itemId, null, "I want to claim this lost report");
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("12. Admin approves claim and associated item status changes to Claimed")
    void testAdminApprovalChangesItemStatus() throws Exception {
        // Finder reports Found item
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Finder2", "finder2@test.edu", "pass123", "Student"))));
        String finderToken = obtainToken("finder2@test.edu", "pass123");

        ItemRequest itemReq = new ItemRequest("Found Wallet", "Leather wallet", "Accessories", "Found", null, null, "Active", null);
        MvcResult itemRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + finderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(itemRes.getResponse().getContentAsString()).get("itemId").asLong();

        // Claimant submits claim
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Claimant2", "claimant2@test.edu", "pass123", "Student"))));
        String claimantToken = obtainToken("claimant2@test.edu", "pass123");

        var claimReq = new com.example.demo.dto.ClaimRequest(itemId, null, "Has my driving license");
        MvcResult claimRes = mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(claimReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long claimId = objectMapper.readTree(claimRes.getResponse().getContentAsString()).get("claimId").asLong();

        // Admin approves the claim
        String adminToken = obtainToken("admin@findit.campus.edu", "Admin@12345");
        var updateReq = new com.example.demo.dto.ClaimStatusUpdateRequest("Approved");
        mockMvc.perform(put("/api/admin/claims/" + claimId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk());

        // Verify the item is now marked as "Claimed"
        MvcResult getRes = mockMvc.perform(get("/api/items/" + itemId))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("Claimed", objectMapper.readTree(getRes.getResponse().getContentAsString()).get("status").asText());

        // Attempting to claim the already Claimed item must be rejected (409 Conflict)
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("LateClaimant", "late@test.edu", "pass123", "Student"))));
        String lateToken = obtainToken("late@test.edu", "pass123");

        var lateReq = new com.example.demo.dto.ClaimRequest(itemId, null, "Too late claim");
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + lateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lateReq)))
                .andExpect(status().isConflict());
    }

    private String obtainToken(String email, String password) throws Exception {
        LoginRequest req = new LoginRequest(email, password);
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
