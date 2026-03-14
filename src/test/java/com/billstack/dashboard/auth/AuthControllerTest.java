package com.billstack.dashboard.auth;

import com.billstack.common.entity.BusinessUser;
import com.billstack.common.enums.UserRole;
import com.billstack.common.repository.BusinessUserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// ─────────────────────────────────────────────────────
// @SpringBootTest     = starts full Spring application
// @AutoConfigureMockMvc = gives MockMvc for fake HTTP calls
// @Transactional      = rolls back DB after every test
//                       so each test starts with clean DB
// @ActiveProfiles     = uses application-test.properties
// ─────────────────────────────────────────────────────
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    // MockMvc makes fake HTTP requests to your controllers
    // No real network needed — everything in memory

    @Autowired
    private ObjectMapper objectMapper;
    // Converts Java objects to JSON string for request body

    @Autowired
    private BusinessUserRepository userRepository;
    // Used in setup methods to directly create test data in DB

    @Autowired
    private PasswordEncoder passwordEncoder;
    // Used to create hashed passwords for test users

    // ─────────────────────────────────────────────────
    // HELPER METHODS
    // These are reusable actions used across multiple tests
    // ─────────────────────────────────────────────────

    // Registers a user and returns the raw response
    private MvcResult registerUser(String fullName,
                                   String email,
                                   String password) throws Exception {
        String json = """
            {
              "fullName": "%s",
              "email": "%s",
              "password": "%s"
            }
        """.formatted(fullName, email, password);

        return mockMvc.perform(
                post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        ).andReturn();
    }

    // Creates a verified user directly in DB
    // Used when you need a ready-to-login user
    // without going through the register + verify flow
    private BusinessUser createVerifiedUser(String email,
                                            String password) {
        return userRepository.save(
                BusinessUser.builder()
                        .fullName("Test User")
                        .email(email)
                        .passwordHash(passwordEncoder.encode(password))
                        .role(UserRole.OWNER)
                        .onboardingCompleted(false)
                        .isActive(true)
                        .emailVerified(true)   // already verified
                        .build()
        );
    }

    // Logs in and extracts JWT token from response
    private String loginAndGetToken(String email,
                                    String password) throws Exception {
        String json = """
            {
              "email": "%s",
              "password": "%s"
            }
        """.formatted(email, password);

        MvcResult result = mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        ).andReturn();

        String response = result.getResponse().getContentAsString();
        // Extract token from JSON response
        return objectMapper.readTree(response)
                .path("data")
                .path("accessToken")
                .asText();
    }


    // ═════════════════════════════════════════════════
    // GROUP 1 — REGISTER TESTS
    // ═════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /auth/register")
    class RegisterTests {

        // ── HAPPY PATH ────────────────────────────────

        @Test
        @DisplayName("✅ Valid data → 201 Created")
        void validData_returns201() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "fullName": "Rahul Sharma",
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.email").value("rahul@test.com"))
                    .andExpect(jsonPath("$.data.fullName").value("Rahul Sharma"))
                    .andExpect(jsonPath("$.data.userId").isNumber())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("verify your email")));
        }

        @Test
        @DisplayName("✅ User saved in DB after register")
        void validData_userSavedInDB() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            // Check DB directly
            boolean exists = userRepository
                    .existsByEmail("rahul@test.com");
            assert exists : "User should exist in DB after register";
        }

        @Test
        @DisplayName("✅ Email not verified after register")
        void afterRegister_emailVerifiedIsFalse() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert !user.getEmailVerified()
                    : "Email should NOT be verified right after register";
        }

        @Test
        @DisplayName("✅ Onboarding not completed after register")
        void afterRegister_onboardingCompletedIsFalse() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert !user.getOnboardingCompleted()
                    : "Onboarding should NOT be complete right after register";
        }

        @Test
        @DisplayName("✅ Verify token generated after register")
        void afterRegister_verifyTokenExists() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert user.getEmailVerifyToken() != null
                    : "Verify token should be generated";
            assert user.getEmailVerifyExpiry() != null
                    : "Verify token expiry should be set";
        }

        @Test
        @DisplayName("✅ Password is hashed in DB — not plain text")
        void afterRegister_passwordIsHashed() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            // Password stored must NOT equal plain text
            assert !user.getPasswordHash().equals("Test@1234")
                    : "Password must be hashed, not plain text";

            // BCrypt hashes start with $2a$
            assert user.getPasswordHash().startsWith("$2a$")
                    : "Password must be BCrypt hashed";
        }

        // ── FAILURE CASES ─────────────────────────────

        @Test
        @DisplayName("❌ Duplicate email → 400 Bad Request")
        void duplicateEmail_returns400() throws Exception {
            // First registration
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            // Second registration same email
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "fullName": "Someone Else",
                          "email": "rahul@test.com",
                          "password": "Other@1234"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message")
                            .value(containsString("already registered")));
        }

        @Test
        @DisplayName("❌ Missing email → 400 Bad Request")
        void missingEmail_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "fullName": "Rahul Sharma",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("❌ Invalid email format → 400 Bad Request")
        void invalidEmailFormat_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "fullName": "Rahul",
                          "email": "not-a-valid-email",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("❌ Missing full name → 400 Bad Request")
        void missingFullName_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("❌ Password too short → 400 Bad Request")
        void shortPassword_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "fullName": "Rahul",
                          "email": "rahul@test.com",
                          "password": "123"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("❌ Empty request body → 400 Bad Request")
        void emptyBody_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{}")
                    )
                    .andExpect(status().isBadRequest());
        }

//        @Test
//        @DisplayName("❌ No content type header → 415")
//        void noContentType_returns415() throws Exception {
//            mockMvc.perform(
//                            post("/auth/register")
//                                    .content("""
//                        {
//                          "fullName": "Rahul",
//                          "email": "rahul@test.com",
//                          "password": "Test@1234"
//                        }
//                    """)
//                            // no .contentType() here
//                    )
//                    .andExpect(status().isUnsupportedMediaType());
//        }
    }


    // ═════════════════════════════════════════════════
    // GROUP 2 — VERIFY EMAIL TESTS
    // ═════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /auth/verify-email")
    class VerifyEmailTests {

        @Test
        @DisplayName("✅ Valid token → 200 OK with access token")
        void validToken_returns200WithToken() throws Exception {
            // Register first
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            // Get token from DB
            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();
            String token = user.getEmailVerifyToken();

            mockMvc.perform(
                            post("/auth/verify-email")
                                    .param("token", token)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.redirectTo")
                            .value("/onboarding"));
        }

        @Test
        @DisplayName("✅ After verify — emailVerified is TRUE in DB")
        void afterVerify_emailVerifiedIsTrue() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();
            String token = user.getEmailVerifyToken();

            mockMvc.perform(
                    post("/auth/verify-email").param("token", token)
            );

            // Reload from DB
            BusinessUser updated = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert updated.getEmailVerified()
                    : "emailVerified should be TRUE after verification";
        }

        @Test
        @DisplayName("✅ After verify — token cleared from DB")
        void afterVerify_tokenClearedFromDB() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();
            String token = user.getEmailVerifyToken();

            mockMvc.perform(
                    post("/auth/verify-email").param("token", token)
            );

            BusinessUser updated = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert updated.getEmailVerifyToken() == null
                    : "Verify token should be NULL after use";
        }

        @Test
        @DisplayName("❌ Wrong token → 400 Bad Request")
        void wrongToken_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/verify-email")
                                    .param("token", "completely-wrong-token")
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("❌ Expired token → 400 Bad Request")
        void expiredToken_returns400() throws Exception {
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            // Manually expire the token in DB
            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();
            String token = user.getEmailVerifyToken();

            // Set expiry to past
            user.setEmailVerifyExpiry(
                    LocalDateTime.now().minusHours(1)
            );
            userRepository.save(user);

            mockMvc.perform(
                            post("/auth/verify-email").param("token", token)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("expired")));
        }

        @Test
        @DisplayName("❌ No token param → 400 Bad Request")
        void noTokenParam_returns400() throws Exception {
            mockMvc.perform(post("/auth/verify-email"))
                    .andExpect(status().isBadRequest());
        }

    }


    // ═════════════════════════════════════════════════
    // GROUP 3 — LOGIN TESTS
    // ═════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /auth/login")
    class LoginTests {

        @Test
        @DisplayName("✅ Valid credentials → 200 OK with token")
        void validCredentials_returns200WithToken() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");

            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.data.onboardingRequired").value(true))
                    .andExpect(jsonPath("$.data.user.email")
                            .value("rahul@test.com"));
        }

        @Test
        @DisplayName("✅ Login updates lastLoginAt in DB")
        void login_updatesLastLoginAt() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");

            mockMvc.perform(
                    post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
            );

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert user.getLastLoginAt() != null
                    : "lastLoginAt should be updated after login";
        }

        @Test
        @DisplayName("❌ Wrong password → 401 Unauthorized")
        void wrongPassword_returns401() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");

            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "WrongPassword"
                        }
                    """)
                    )
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("❌ Email does not exist → 401 Unauthorized")
        void emailNotFound_returns401() throws Exception {
            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "nobody@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("❌ Email not verified → 401 Unauthorized")
        void emailNotVerified_returns401() throws Exception {
            // Register but do NOT verify email
            registerUser("Rahul", "rahul@test.com", "Test@1234");

            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("verify your email")));
        }

        @Test
        @DisplayName("❌ Account deactivated → 401 Unauthorized")
        void deactivatedAccount_returns401() throws Exception {
            // Create user then deactivate
            BusinessUser user =
                    createVerifiedUser("rahul@test.com", "Test@1234");
            user.setIsActive(false);
            userRepository.save(user);

            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com",
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("deactivated")));
        }

        @Test
        @DisplayName("❌ Missing email field → 400 Bad Request")
        void missingEmail_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "password": "Test@1234"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("❌ Missing password field → 400 Bad Request")
        void missingPassword_returns400() throws Exception {
            mockMvc.perform(
                            post("/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                        {
                          "email": "rahul@test.com"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }
    }


    // ═════════════════════════════════════════════════
    // GROUP 4 — /auth/me TESTS
    // ═════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /auth/me")
    class GetMeTests {

        @Test
        @DisplayName("✅ Valid token → 200 OK with user info")
        void validToken_returns200() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            mockMvc.perform(
                            get("/auth/me")
                                    .header("Authorization", "Bearer " + token)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.email")
                            .value("rahul@test.com"));
        }

        @Test
        @DisplayName("❌ No token → 401 Unauthorized")
        void noToken_returns401() throws Exception {
            mockMvc.perform(get("/auth/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("❌ Fake token → 401 Unauthorized")
        void fakeToken_returns401() throws Exception {
            mockMvc.perform(
                            get("/auth/me")
                                    .header("Authorization",
                                            "Bearer this.is.a.fake.token")
                    )
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("❌ Token without Bearer prefix → 401")
        void tokenWithoutBearer_returns401() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            mockMvc.perform(
                            get("/auth/me")
                                    .header("Authorization", token) // no "Bearer "
                    )
                    .andExpect(status().isUnauthorized());
        }
    }


    // ═════════════════════════════════════════════════
    // GROUP 5 — ONBOARDING TESTS
    // ═════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /auth/onboarding")
    class OnboardingTests {

        @Test
        @DisplayName("✅ Valid data → 200 OK with businessId")
        void validData_returns200WithBusinessId() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            mockMvc.perform(
                            post("/auth/onboarding")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .header("Authorization", "Bearer " + token)
                                    .content("""
                        {
                          "companyName": "ABC College",
                          "companyEmail": "contact@abccollege.com",
                          "businessType": "EdTech",
                          "websiteUrl": "https://abccollege.com"
                        }
                    """)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.businessId").isNumber())
                    .andExpect(jsonPath("$.data.businessName")
                            .value("ABC College"))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
        }

        @Test
        @DisplayName("✅ After onboarding — user linked to business in DB")
        void afterOnboarding_userLinkedToBusiness() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            mockMvc.perform(
                    post("/auth/onboarding")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + token)
                            .content("""
                        {
                          "companyName": "ABC College",
                          "companyEmail": "contact@abc.com",
                          "businessType": "EdTech",
                          "websiteUrl": "https://abc.com"
                        }
                    """)
            );

            BusinessUser user = userRepository
                    .findByEmail("rahul@test.com").orElseThrow();

            assert user.getBusiness() != null
                    : "User must be linked to a business after onboarding";
            assert user.getOnboardingCompleted()
                    : "onboardingCompleted must be TRUE after onboarding";
        }

//        @Test
//        @DisplayName("❌ No token → 401 Unauthorized")
//        void noToken_returns401() throws Exception {
//            mockMvc.perform(
//                            post("/auth/onboarding")
//                                    .contentType(MediaType.APPLICATION_JSON)
//                                    .content("""
//                        {
//                          "companyName": "ABC College",
//                          "companyEmail": "contact@abc.com"
//                        }
//                    """)
//                    )
//                    .andExpect(status().isUnauthorized());
//        }

//        @Test
//        @DisplayName("❌ No token → 401 Unauthorized")
//        void noToken_returns401() throws Exception {
//            mockMvc.perform(
//                            post("/auth/onboarding")
//                                    .contentType(MediaType.APPLICATION_JSON)
//                                    // ← send valid body so validation passes
//                                    // security check runs after validation
//                                    .content("""
//                {
//                  "companyName": "ABC College",
//                  "companyEmail": "contact@abc.com",
//                  "businessType": "EdTech",
//                  "websiteUrl": "https://abc.com"
//                }
//            """)
//                            // ← no Authorization header
//                    )
//                    .andExpect(status().isUnauthorized()); // 401
//        }


        @Test
        @DisplayName("❌ Missing company name → 400 Bad Request")
        void missingCompanyName_returns400() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            mockMvc.perform(
                            post("/auth/onboarding")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .header("Authorization", "Bearer " + token)
                                    .content("""
                        {
                          "companyEmail": "contact@abc.com"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("❌ Duplicate company email → 400 Bad Request")
        void duplicateCompanyEmail_returns400() throws Exception {
            // First user completes onboarding
            createVerifiedUser("user1@test.com", "Test@1234");
            String token1 = loginAndGetToken(
                    "user1@test.com", "Test@1234"
            );

            mockMvc.perform(
                    post("/auth/onboarding")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + token1)
                            .content("""
                        {
                          "companyName": "Company One",
                          "companyEmail": "contact@company.com"
                        }
                    """)
            );

            // Second user tries same company email
            createVerifiedUser("user2@test.com", "Test@1234");
            String token2 = loginAndGetToken(
                    "user2@test.com", "Test@1234"
            );

            mockMvc.perform(
                            post("/auth/onboarding")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .header("Authorization", "Bearer " + token2)
                                    .content("""
                        {
                          "companyName": "Company Two",
                          "companyEmail": "contact@company.com"
                        }
                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("already registered")));
        }

        @Test
        @DisplayName("❌ Onboarding twice → 400 Bad Request")
        void onboardingTwice_returns400() throws Exception {
            createVerifiedUser("rahul@test.com", "Test@1234");
            String token = loginAndGetToken(
                    "rahul@test.com", "Test@1234"
            );

            String body = """
                {
                  "companyName": "ABC College",
                  "companyEmail": "contact@abc.com"
                }
            """;

            // First onboarding — should succeed
            mockMvc.perform(
                            post("/auth/onboarding")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .header("Authorization", "Bearer " + token)
                                    .content(body)
                    )
                    .andExpect(status().isOk());

            // Second onboarding — should fail
            mockMvc.perform(
                            post("/auth/onboarding")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .header("Authorization", "Bearer " + token)
                                    .content(body)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message")
                            .value(containsString("already completed")));
        }
    }
}