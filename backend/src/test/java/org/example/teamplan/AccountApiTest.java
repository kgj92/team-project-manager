package org.example.teamplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/** 로컬 DB를 쓴다. 테스트마다 트랜잭션을 되돌린다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TeamRepository teamRepository;

    @Test
    void nameCanBeChanged() throws Exception {
        String token = signup(newEmail());
        send(patch("/api/me"), token, "{\"name\":\" 새 이름 \"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"));
        send(patch("/api/me"), token, "{\"name\":\"   \"}").andExpect(status().isBadRequest());
        send(patch("/api/me"), token, "{\"name\":\"" + "가".repeat(21) + "\"}").andExpect(status().isBadRequest());
        send(get("/api/me"), token, "").andExpect(jsonPath("$.name").value("새 이름"));
    }

    @Test
    void passwordChangeRevokesOldTokens() throws Exception {
        String email = newEmail();
        String oldToken = signup(email);
        send(put("/api/me/password"), oldToken, password("wrong-pass", "newpass123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_MISMATCH"));
        send(put("/api/me/password"), oldToken, password("pass1234", "short"))
                .andExpect(status().isBadRequest());

        String body = send(put("/api/me/password"), oldToken, password("pass1234", "newpass123"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String newToken = JsonPath.read(body, "$.accessToken");

        send(get("/api/me"), oldToken, "").andExpect(status().isUnauthorized());
        send(get("/api/me"), newToken, "").andExpect(status().isOk());
        login(email, "pass1234").andExpect(status().isUnauthorized());
        login(email, "newpass123").andExpect(status().isOk());
    }

    @Test
    void wrongCurrentPasswordAlsoLocksLogin() throws Exception {
        String email = newEmail();
        String token = signup(email);
        for (int i = 0; i < 5; i++) {
            send(put("/api/me/password"), token, password("wrong-pass", "newpass123"))
                    .andExpect(status().isBadRequest());
        }
        send(put("/api/me/password"), token, password("pass1234", "newpass123"))
                .andExpect(status().isTooManyRequests());
        login(email, "pass1234").andExpect(status().isTooManyRequests());
    }

    @Test
    void deletingAccountDelegatesOrDeletesTeams() throws Exception {
        String email = newEmail();
        String leader = signup(email);
        Long leaderId = userRepository.findByEmail(email).getId();
        String memberEmail = newEmail();
        String member = signup(memberEmail);

        String shared = createTeam(leader, "함께");
        int sharedId = JsonPath.read(shared, "$.teamId");
        String inviteToken = JsonPath.read(shared, "$.inviteToken");
        send(post("/api/invites/" + inviteToken + "/join"), member, "").andExpect(status().isOk());
        int aloneId = JsonPath.read(createTeam(leader, "혼자"), "$.teamId");

        send(delete("/api/me"), leader, "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.teamsToDelete.length()").value(1))
                .andExpect(jsonPath("$.teamsToDelete[0].teamId").value(aloneId));
        send(get("/api/teams"), leader, "").andExpect(jsonPath("$.teams.length()").value(2));

        send(delete("/api/me?confirmTeamDeletion=true"), leader, "").andExpect(status().isNoContent());

        assertFalse(userRepository.existsById(leaderId));
        assertFalse(teamRepository.existsById((long) aloneId));
        assertEquals(userRepository.findByEmail(memberEmail).getId(),
                teamRepository.findById((long) sharedId).orElseThrow().getLeaderUserId());
        send(get("/api/me"), leader, "").andExpect(status().isUnauthorized());
        login(email, "pass1234").andExpect(status().isUnauthorized());
    }

    private String newEmail() {
        return "account-" + UUID.randomUUID() + "@example.com";
    }

    private String signup(String email) throws Exception {
        String body = send(post("/api/auth/signup"), null, "{\"name\":\"테스터\",\"email\":\"" + email
                + "\",\"password\":\"pass1234\",\"termsAccepted\":true,\"privacyAccepted\":true}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions login(String email, String password) throws Exception {
        return send(post("/api/auth/login"), null, "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private String createTeam(String token, String name) throws Exception {
        return send(post("/api/teams"), token, "{\"name\":\"" + name + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private String password(String current, String next) {
        return "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
