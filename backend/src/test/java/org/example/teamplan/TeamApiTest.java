package org.example.teamplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.UserRepository;
import org.example.teamplan.service.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/** 로컬 DB를 쓴다. 테스트마다 트랜잭션을 되돌리므로 만든 회원과 팀은 남지 않는다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeamApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private MembershipRepository membershipRepository;
    @Autowired
    private TokenService tokenService;

    @Test
    void createdTeamCanBeJoinedByLinkAndCode() throws Exception {
        String leader = tokenService.issue(newUser());
        String body = createTeam(leader, " 새 팀 ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("새 팀"))
                .andExpect(jsonPath("$.myRole").value("LEADER"))
                .andExpect(jsonPath("$.memberCount").value(1))
                .andReturn().getResponse().getContentAsString();
        int teamId = JsonPath.read(body, "$.teamId");
        String inviteToken = JsonPath.read(body, "$.inviteToken");
        String inviteCode = JsonPath.read(body, "$.inviteCode");
        assertEquals(true, inviteCode.matches("[A-HJ-NP-Z2-9]{8}"));

        mockMvc.perform(get("/api/invites/" + inviteToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.teamName").value("새 팀"));

        String byLink = tokenService.issue(newUser());
        send(byLink, "/api/invites/" + inviteToken + "/join", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamId").value(teamId))
                .andExpect(jsonPath("$.alreadyMember").value(false));
        send(byLink, "/api/invites/" + inviteToken + "/join", "")
                .andExpect(jsonPath("$.alreadyMember").value(true));

        String byCode = tokenService.issue(newUser());
        joinByCode(byCode, " " + inviteCode.toLowerCase() + " ").andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyMember").value(false));

        read(byCode, "/api/teams").andExpect(jsonPath("$.teams.length()").value(1))
                .andExpect(jsonPath("$.teams[0].myRole").value("MEMBER"))
                .andExpect(jsonPath("$.teams[0].memberCount").value(3));
        read(byCode, "/api/teams/" + teamId).andExpect(jsonPath("$.name").value("새 팀"));
        read(byCode, "/api/teams/" + teamId + "/invite").andExpect(jsonPath("$.inviteCode").value(inviteCode));
        read(byCode, "/api/teams/" + teamId + "/tasks").andExpect(status().isOk());

        String outsider = tokenService.issue(newUser());
        read(outsider, "/api/teams").andExpect(jsonPath("$.teams.length()").value(0));
        read(outsider, "/api/teams/" + teamId).andExpect(status().isForbidden());
        read(outsider, "/api/teams/" + teamId + "/invite").andExpect(status().isForbidden());
        read(outsider, "/api/teams/999999999").andExpect(status().isNotFound());
    }

    @Test
    void invalidInviteAndRequestsAreRejected() throws Exception {
        String token = tokenService.issue(newUser());
        createTeam(token, "   ").andExpect(status().isBadRequest());
        createTeam(token, "가".repeat(31)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/invites/no-such-token")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVITE_INVALID"));
        send(token, "/api/invites/no-such-token/join", "").andExpect(status().isNotFound());
        mockMvc.perform(post("/api/invites/no-such-token/join")).andExpect(status().isUnauthorized());

        for (int i = 0; i < 10; i++) {
            joinByCode(token, "ZZZZZZZZ").andExpect(status().isNotFound());
        }
        // 이후에는 맞는 코드도 거부한다
        joinByCode(token, "K7M2QX9A").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }

    @Test
    void teamAndMemberLimitsApply() throws Exception {
        String busy = tokenService.issue(newUser());
        for (int i = 0; i < 10; i++) {
            createTeam(busy, "팀 " + i).andExpect(status().isCreated());
        }
        createTeam(busy, "열한 번째").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_LIMIT_REACHED"));
        joinByCode(busy, "K7M2QX9A").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_LIMIT_REACHED"));

        for (long count = membershipRepository.countByTeamId(1L); count < 30; count++) {
            membershipRepository.save(new Membership(null, 1L, newUser(), Instant.now()));
        }
        joinByCode(tokenService.issue(newUser()), "K7M2QX9A").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_FULL"));
    }

    private Long newUser() {
        String email = "team-" + UUID.randomUUID() + "@example.com";
        return userRepository.save(new User("테스터", email, "!no-login", Instant.now())).getId();
    }

    private ResultActions createTeam(String token, String name) throws Exception {
        return send(token, "/api/teams", "{\"name\":\"" + name + "\"}");
    }

    private ResultActions joinByCode(String token, String code) throws Exception {
        return send(token, "/api/teams/join-by-code", "{\"code\":\"" + code + "\"}");
    }

    private ResultActions read(String token, String path) throws Exception {
        return mockMvc.perform(get(path).header("Authorization", "Bearer " + token));
    }

    private ResultActions send(String token, String path, String body) throws Exception {
        return mockMvc.perform(post(path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
