package com.dhafer.claims;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {"app.demo-data=true", "app.demo-password=TestPass123!"})
@AutoConfigureMockMvc
class ClaimsApiIntegrationTest {
    private static final String PASSWORD = "TestPass123!";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String email, String password) throws Exception {
        String body = json.writeValueAsString(java.util.Map.of("email", email, "password", password));
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("token").asText();
    }

    private String registerAndLogin() throws Exception {
        String email = "member-" + UUID.randomUUID() + "@example.com";
        String body = json.writeValueAsString(java.util.Map.of(
                "email", email, "password", PASSWORD, "fullName", "Test Member"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return login(email, PASSWORD);
    }

    private ResultActions submit(String token, String type, String amount) throws Exception {
        String body = """
                {"type":"%s","serviceDate":"2026-03-10","amount":%s,"description":"visit"}
                """.formatted(type, amount);
        return mvc.perform(post("/api/claims").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long submitId(String token, String type, String amount) throws Exception {
        String res = submit(token, type, amount).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions act(String token, String path) throws Exception {
        return mvc.perform(post(path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
    }

    @Test
    void fullClaimLifecycleWithRoles() throws Exception {
        String member = registerAndLogin();
        String adjuster = login("adjuster@example.com", PASSWORD);
        String admin = login("admin@example.com", PASSWORD);

        long id = submitId(member, "CONSULTATION", "200.00");

        // a member cannot decide on claims
        act(member, "/api/claims/" + id + "/approve").andExpect(status().isForbidden());
        // approval before review is an invalid transition
        act(adjuster, "/api/claims/" + id + "/approve").andExpect(status().isConflict());

        act(adjuster, "/api/claims/" + id + "/review").andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UNDER_REVIEW")));
        // consultation: cap 100, rate 70% -> 70.00
        act(adjuster, "/api/claims/" + id + "/approve").andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPROVED")))
                .andExpect(jsonPath("$.approvedAmount", is(70.0)));

        // only admins pay
        act(adjuster, "/api/claims/" + id + "/pay").andExpect(status().isForbidden());
        act(admin, "/api/claims/" + id + "/pay").andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PAID")));

        mvc.perform(get("/api/claims/" + id + "/history").header("Authorization", "Bearer " + member))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].to", is("SUBMITTED")))
                .andExpect(jsonPath("$[3].to", is("PAID")));
    }

    @Test
    void membersOnlySeeTheirOwnClaims() throws Exception {
        String alice = registerAndLogin();
        String bob = registerAndLogin();
        long id = submitId(alice, "PHARMACY", "40.00");

        mvc.perform(get("/api/claims/" + id).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/claims").header("Authorization", "Bearer " + bob))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/claims").header("Authorization", "Bearer " + alice))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void rejectionNeedsAReasonAndMemberCanCancelBeforeReview() throws Exception {
        String member = registerAndLogin();
        String adjuster = login("adjuster@example.com", PASSWORD);

        long toReject = submitId(member, "DENTAL", "120.00");
        act(adjuster, "/api/claims/" + toReject + "/review").andExpect(status().isOk());
        mvc.perform(post("/api/claims/" + toReject + "/reject").header("Authorization", "Bearer " + adjuster)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/claims/" + toReject + "/reject").header("Authorization", "Bearer " + adjuster)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Not covered\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("REJECTED")));

        long toCancel = submitId(member, "OPTICAL", "60.00");
        act(member, "/api/claims/" + toCancel + "/cancel").andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
        act(adjuster, "/api/claims/" + toCancel + "/review").andExpect(status().isConflict());
    }

    @Test
    void annualLimitCapsTheReimbursement() throws Exception {
        String member = registerAndLogin();
        String adjuster = login("adjuster@example.com", PASSWORD);
        // hospital: no cap, rate 90%. Default annual limit is 5000.
        long first = submitId(member, "HOSPITAL", "5000.00");
        act(adjuster, "/api/claims/" + first + "/review").andExpect(status().isOk());
        act(adjuster, "/api/claims/" + first + "/approve").andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAmount", is(4500.0)));

        long second = submitId(member, "HOSPITAL", "1000.00");
        act(adjuster, "/api/claims/" + second + "/review").andExpect(status().isOk());
        // only 500.00 of the allowance is left (900 would otherwise be due)
        act(adjuster, "/api/claims/" + second + "/approve").andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAmount", is(500.0)));
    }

    @Test
    void authAndValidationRules() throws Exception {
        mvc.perform(get("/api/claims")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/claims").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());

        String member = registerAndLogin();
        submit(member, "CONSULTATION", "-5").andExpect(status().isBadRequest());
        submit(member, "NOT_A_TYPE", "10").andExpect(status().is4xxClientError());

        String dup = json.writeValueAsString(java.util.Map.of(
                "email", "admin@example.com", "password", PASSWORD, "fullName", "X Y"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(dup))
                .andExpect(status().isConflict());

        String wrong = json.writeValueAsString(java.util.Map.of("email", "admin@example.com", "password", "nope"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminsChangeCoverageRules() throws Exception {
        String member = registerAndLogin();
        String admin = login("admin@example.com", PASSWORD);
        String body = "{\"coverageRate\":0.75,\"perClaimCap\":120.00}";

        mvc.perform(put("/api/coverage-rules/CONSULTATION").header("Authorization", "Bearer " + member)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(put("/api/coverage-rules/CONSULTATION").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.coverageRate", is(0.75)));
        // restore the seeded rule so other tests keep their expectations
        mvc.perform(put("/api/coverage-rules/CONSULTATION").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"coverageRate\":0.70,\"perClaimCap\":100.00}"))
                .andExpect(status().isOk());
    }
}
