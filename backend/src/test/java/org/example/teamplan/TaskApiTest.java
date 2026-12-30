package org.example.teamplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import org.example.teamplan.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TaskApiTest extends ApiTestSupport {

    private static final String FRONT = "http://localhost:3000";

    @Autowired
    private TaskRepository taskRepository;

    private Member leader;
    private Member member;
    private Member outsider;
    private Team team;
    private String tasks;

    @BeforeEach
    void setUp() throws Exception {
        leader = signup("팀장");
        member = signup("팀원");
        outsider = signup("외부인");
        team = createTeam(leader);
        join(member, team);
        tasks = "/api/teams/" + team.teamId() + "/tasks";
    }

    @Test
    void createdTaskIsSavedInDatabase() throws Exception {
        int taskId = createTask(member, team,
                "{\"title\":\"새 업무\",\"assigneeUserIds\":[" + member.userId() + "]}");
        assertEquals("새 업무", taskRepository.findById((long) taskId).orElseThrow().getTitle());
        send(get(tasks), leader.token(), "")
                .andExpect(jsonPath("$.summary.total").value(1))
                .andExpect(jsonPath("$.tasks[0].status").value("TODO"))
                .andExpect(jsonPath("$.tasks[0].assignees[0].userId").value(member.userId()));
    }

    @Test
    void listIsOrderedByDueDateWithEmptyLast() throws Exception {
        int none = createTask(leader, team, "{\"title\":\"a\"}");
        int later = createTask(leader, team, "{\"title\":\"b\",\"dueDate\":\"2031-02-01\"}");
        int sooner = createTask(leader, team, "{\"title\":\"c\",\"dueDate\":\"2031-01-01\"}");
        send(get(tasks), leader.token(), "")
                .andExpect(jsonPath("$.tasks[0].taskId").value(sooner))
                .andExpect(jsonPath("$.tasks[1].taskId").value(later))
                .andExpect(jsonPath("$.tasks[2].taskId").value(none));
    }

    @Test
    void invalidRequestIsNotSaved() throws Exception {
        send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(tasks), leader.token(),
                "{\"title\":\"  \"}").andExpect(status().isBadRequest());
        send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(tasks), leader.token(),
                "{\"title\":\"a\",\"assigneeUserIds\":[" + outsider.userId() + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_MEMBER"));
        send(get(tasks), leader.token(), "").andExpect(jsonPath("$.summary.total").value(0));
    }

    @Test
    void updateReplacesTaskButKeepsStatus() throws Exception {
        String yesterday = LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(1).toString();
        int taskId = createTask(leader, team, "{\"title\":\"a\",\"dueDate\":\"" + yesterday
                + "\",\"assigneeUserIds\":[" + leader.userId() + "]}");
        String url = tasks + "/" + taskId;
        send(patch(url + "/status"), member.token(), "{\"status\":\"IN_PROGRESS\"}")
                .andExpect(jsonPath("$.deadlineState").value("LATE"));

        // 이미 담당자인 사람을 남긴 채 바꿔도 저장된다
        send(put(url), member.token(), "{\"title\":\" 바뀐 제목 \",\"description\":\"설명\",\"dueDate\":null,"
                + "\"assigneeUserIds\":[" + leader.userId() + "," + member.userId() + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("바뀐 제목"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignees.length()").value(2));
        send(get(url), leader.token(), "")
                .andExpect(jsonPath("$.description").value("설명"))
                .andExpect(jsonPath("$.assignees.length()").value(2));

        send(put(url), leader.token(), "{\"title\":\"a\",\"description\":\"\",\"assigneeUserIds\":[]}")
                .andExpect(status().isBadRequest());
        send(get(url), leader.token(), "").andExpect(jsonPath("$.title").value("바뀐 제목"));
    }

    @Test
    void deletedTaskIsGoneAndOtherTeamsAreHidden() throws Exception {
        int taskId = createTask(leader, team, "{\"title\":\"a\"}");
        Team other = createTeam(outsider);
        send(get("/api/teams/" + other.teamId() + "/tasks/" + taskId), outsider.token(), "")
                .andExpect(status().isNotFound());
        send(delete("/api/teams/" + other.teamId() + "/tasks/" + taskId), outsider.token(), "")
                .andExpect(status().isNotFound());
        send(delete(tasks + "/" + taskId), outsider.token(), "").andExpect(status().isForbidden());

        send(delete(tasks + "/" + taskId), leader.token(), "").andExpect(status().isNoContent());
        send(get(tasks + "/" + taskId), leader.token(), "")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
        send(delete(tasks + "/" + taskId), leader.token(), "").andExpect(status().isNotFound());
    }

    @Test
    void dashboardSplitsSharedWork() throws Exception {
        createTask(leader, team, "{\"title\":\"a\",\"assigneeUserIds\":[" + leader.userId() + "," + member.userId() + "]}");
        createTask(leader, team, "{\"title\":\"b\"}");
        send(get("/api/teams/" + team.teamId() + "/dashboard"), leader.token(), "")
                .andExpect(jsonPath("$.summary.total").value(2))
                .andExpect(jsonPath("$.summary.unassigned").value(1))
                .andExpect(jsonPath("$.workloads[0].load").value(0.5))
                .andExpect(jsonPath("$.workloads[1].load").value(0.5));
    }

    @Test
    void corsAllowsOnlyLocalFrontend() throws Exception {
        mockMvc.perform(options(tasks)
                        .header("Origin", FRONT)
                        .header("Access-Control-Request-Method", "PATCH")
                        .header("Access-Control-Request-Headers", "Content-Type, Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONT));
        mockMvc.perform(get(tasks).header("Origin", "http://127.0.0.1:3000"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
