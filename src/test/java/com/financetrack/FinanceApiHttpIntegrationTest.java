package com.financetrack;

import com.financetrack.budget.Budget;
import com.financetrack.budget.BudgetRepository;
import com.financetrack.customer.Customer;
import com.financetrack.customer.CustomerRepository;
import com.financetrack.security.AppUser;
import com.financetrack.security.AppUserRepository;
import com.financetrack.security.Role;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-level integration checks for MVC, actual JWT filters, validation, JPA and services.
 * Uses disposable H2 (test scope only), never the user's Docker/PostgreSQL database.
 * Each test transaction rolls back its own fixture data.
 */
@SpringBootTest(properties = {
        "spring.docker.compose.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:financetrack_point06;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "FINANCETRACK_ADMIN_EMAIL=",
        "FINANCETRACK_ADMIN_PASSWORD=",
        // Deliberately fixed, test-only secret; never used in the running application.
        "FINANCETRACK_JWT_SECRET=RmluYW5jZVRyYWNrVGVzdE9ubHlTZWNyZXRLZXlGb3JJbnRlZ3JhdGlvblRlc3RzIQ=="
})
@AutoConfigureMockMvc
@Transactional
class FinanceApiHttpIntegrationTest {

    private static final String ADMIN_EMAIL = "api-test-admin@example.invalid";
    private static final String STAFF_EMAIL = "api-test-staff@example.invalid";
    private static final String USER_EMAIL = "api-test-user@example.invalid";
    private static final String TEST_PASSWORD = "IntegrationTestPassword123!";

    @Autowired private MockMvc mvc;
    @Autowired private CustomerRepository customers;
    @Autowired private AppUserRepository users;
    @Autowired private BudgetRepository budgets;
    @Autowired private PasswordEncoder passwords;
    @Autowired private JwtEncoder jwtEncoder;

    private Customer ownCustomer;
    private Customer otherCustomer;

    @BeforeEach
    void prepareData() {
        ownCustomer = customer("API Test User", USER_EMAIL);
        otherCustomer = customer("Other Account", "api-test-other@example.invalid");
        user(ADMIN_EMAIL, Role.ADMIN, null);
        user(STAFF_EMAIL, Role.STAFF, null);
        user(USER_EMAIL, Role.USER, ownCustomer);
        budget(ownCustomer, "Groceries", "3000.00");
        budget(otherCustomer, "Rent", "15000.00");
    }

    private Customer customer(String name, String email) {
        Customer customer = new Customer();
        customer.setName(name);
        customer.setEmail(email);
        customer.setCity("Delhi");
        return customers.save(customer);
    }

    private void user(String email, Role role, Customer customer) {
        AppUser appUser = new AppUser();
        appUser.setEmail(email);
        appUser.setPasswordHash(passwords.encode(TEST_PASSWORD));
        appUser.setRole(role);
        appUser.setCustomer(customer);
        users.save(appUser);
    }

    private void budget(Customer customer, String category, String limit) {
        Budget budget = new Budget();
        budget.setCustomer(customer);
        budget.setCategory(category);
        budget.setMonth("2026-12");
        budget.setLimitAmount(new BigDecimal(limit));
        budgets.save(budget);
    }

    private String token(Role role) {
        String email = switch (role) {
            case ADMIN -> ADMIN_EMAIL;
            case STAFF -> STAFF_EMAIL;
            case USER -> USER_EMAIL;
        };
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("financetrack")
                .subject(email)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .claim("roles", List.of(role.name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String authorization(Role role) {
        return "Bearer " + token(role);
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedBudgetEndpointRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/v1/budgets"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanLogInAndReceiveRealJwt() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"password\":\"" + TEST_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void incorrectLoginPasswordReturns401() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"password\":\"incorrect-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanReadPaginatedBudgets() throws Exception {
        mvc.perform(get("/api/v1/budgets")
                        .header("Authorization", authorization(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[1].category").exists());
    }

    @Test
    void staffCanReadBudgetsButCannotDeleteCustomers() throws Exception {
        String bearer = authorization(Role.STAFF);
        mvc.perform(get("/api/v1/budgets").header("Authorization", bearer))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/customers/999999999").header("Authorization", bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    void normalUserCanReadOwnProfileAndOnlyOwnBudgets() throws Exception {
        String bearer = authorization(Role.USER);
        mvc.perform(get("/api/v1/my/profile").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ownCustomer.getId().intValue()))
                .andExpect(jsonPath("$.email").value(USER_EMAIL));
        mvc.perform(get("/api/v1/my/budgets").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].category").value("Groceries"));
    }

    @Test
    void normalUserCannotReadOtherCustomerThroughAdminEndpoints() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}", otherCustomer.getId())
                        .header("Authorization", authorization(Role.USER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void negativeExpenseIsRejectedWithValidationMessage() throws Exception {
        mvc.perform(post("/api/v1/expenses")
                        .header("Authorization", authorization(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + ownCustomer.getId()
                                + ",\"category\":\"Groceries\",\"amount\":-50,"
                                + "\"expenseDate\":\"2026-12-11\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("amount")));
    }

    @Test
    void validExpenseCanBeCreatedOverHttp() throws Exception {
        mvc.perform(post("/api/v1/expenses")
                        .header("Authorization", authorization(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + ownCustomer.getId()
                                + ",\"category\":\"Groceries\",\"amount\":250.50,"
                                + "\"expenseDate\":\"2026-12-11\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(ownCustomer.getId().intValue()))
                .andExpect(jsonPath("$.category").value("Groceries"));
    }

    @Test
    void missingCustomerReturnsSafe404Error() throws Exception {
        mvc.perform(get("/api/v1/customers/999999999")
                        .header("Authorization", authorization(Role.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void invalidRegistrationEmailReturns400() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demo\",\"email\":\"not-an-email\","
                                + "\"password\":\"IntegrationTestPassword123!\",\"city\":\"Delhi\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
