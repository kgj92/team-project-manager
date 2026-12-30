package org.example.teamplan;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/** 로컬 DB를 쓴다. 필요한 회원과 팀을 직접 만들고 테스트마다 트랜잭션을 되돌린다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    protected record Member(String email, String token, int userId) {
    }

    protected record Team(int teamId, String inviteToken, String inviteCode) {
    }

    protected Member signup(String name) throws Exception {
        String email = "test-" + UUID.randomUUID() + "@example.com";
        String body = send(post("/api/auth/signup"), null, "{\"name\":\"" + name + "\",\"email\":\"" + email
                + "\",\"password\":\"pass1234\",\"termsAccepted\":true,\"privacyAccepted\":true}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Member(email, JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.userId"));
    }

    protected Team createTeam(Member leader) throws Exception {
        String body = send(post("/api/teams"), leader.token(), "{\"name\":\"테스트 팀\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Team(JsonPath.read(body, "$.teamId"), JsonPath.read(body, "$.inviteToken"),
                JsonPath.read(body, "$.inviteCode"));
    }

    protected void join(Member member, Team team) throws Exception {
        send(post("/api/invites/" + team.inviteToken() + "/join"), member.token(), "").andExpect(status().isOk());
    }

    protected int createTask(Member member, Team team, String body) throws Exception {
        String response = send(post("/api/teams/" + team.teamId() + "/tasks"), member.token(), body)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.taskId");
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
