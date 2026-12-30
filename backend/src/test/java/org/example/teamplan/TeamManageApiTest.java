package org.example.teamplan;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TeamManageApiTest extends ApiTestSupport {

    private Member leader;
    private Member member;
    private Team team;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        leader = signup("팀장");
        member = signup("팀원");
        team = createTeam(leader);
        join(member, team);
        base = "/api/teams/" + team.teamId();
    }

    @Test
    void onlyLeaderCanReissueAndOldInviteStopsWorking() throws Exception {
        send(post(base + "/invite/reissue"), member.token(), "")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("LEADER_ONLY"));
        send(post(base + "/invite/reissue"), leader.token(), "").andExpect(status().isOk());
        send(get("/api/invites/" + team.inviteToken()), null, "").andExpect(status().isNotFound());
    }

    @Test
    void removedMemberLosesAccessAndAssignments() throws Exception {
        createTask(member, team, "{\"title\":\"a\",\"assigneeUserIds\":[" + member.userId() + "]}");
        send(delete(base + "/members/" + leader.userId()), member.token(), "").andExpect(status().isForbidden());
        send(delete(base + "/members/" + leader.userId()), leader.token(), "")
                .andExpect(jsonPath("$.code").value("LEADER_CANNOT_BE_REMOVED"));
        send(delete(base + "/members/" + member.userId()), leader.token(), "").andExpect(status().isNoContent());
        send(delete(base + "/members/" + member.userId()), leader.token(), "")
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        send(get(base + "/tasks"), member.token(), "").andExpect(status().isForbidden());
        send(get(base + "/tasks"), leader.token(), "")
                .andExpect(jsonPath("$.summary.unassigned").value(1))
                .andExpect(jsonPath("$.tasks[0].createdBy.name").doesNotExist());
    }

    @Test
    void leadershipCanBeDelegated() throws Exception {
        send(post(base + "/leader"), leader.token(), "{\"userId\":" + leader.userId() + "}")
                .andExpect(jsonPath("$.code").value("INVALID_LEADER_TARGET"));
        send(post(base + "/leader"), leader.token(), "{\"userId\":999999999}")
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        send(post(base + "/leader"), leader.token(), "{}").andExpect(status().isBadRequest());
        send(post(base + "/leader"), leader.token(), "{\"userId\":" + member.userId() + "}")
                .andExpect(jsonPath("$.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.leaderUserId").value(member.userId()));
        send(post(base + "/invite/reissue"), leader.token(), "").andExpect(status().isForbidden());
    }

    @Test
    void leavingLeaderHandsOverAndLastMemberDeletesTeam() throws Exception {
        send(delete(base + "/members/me"), leader.token(), "")
                .andExpect(jsonPath("$.teamDeleted").value(false))
                .andExpect(jsonPath("$.newLeaderUserId").value(member.userId()));
        send(delete(base + "/members/me"), member.token(), "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.teamsToDelete[0].teamId").value(team.teamId()));
        send(delete(base + "/members/me?confirmTeamDeletion=true"), member.token(), "")
                .andExpect(jsonPath("$.teamDeleted").value(true));
        send(get(base), member.token(), "").andExpect(status().isNotFound());
    }
}
