package org.example.teamplan;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 메모리 저장소를 쓰므로 테스트마다 컨텍스트를 새로 만들어 가상 데이터를 처음 상태로 돌린다. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(LoginAsDevUser.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TaskApiTest {

    private static final String FRONT = "http://localhost:3000";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createdTaskAppearsInList() throws Exception {
        mockMvc.perform(post("/api/teams/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"새 업무\",\"description\":\"\",\"dueDate\":null,\"assigneeUserIds\":[2]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.assignees[0].userId").value(2));

        mockMvc.perform(get("/api/teams/1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(10))
                .andExpect(jsonPath("$.tasks[?(@.title == '새 업무')]").exists());
    }

    @Test
    void invalidRequestIsNotSaved() throws Exception {
        mockMvc.perform(post("/api/teams/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mockMvc.perform(post("/api/teams/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"a\",\"assigneeUserIds\":[5]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_MEMBER"));

        mockMvc.perform(get("/api/teams/1/tasks"))
                .andExpect(jsonPath("$.summary.total").value(9));
    }

    @Test
    void statusCanMoveInAnyDirection() throws Exception {
        // 6번은 지난 마감일의 완료 업무
        changeStatus(1, 6, "{\"status\":\"TODO\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.deadlineState").value("LATE"))
                .andExpect(jsonPath("$.assignees.length()").value(4));
        changeStatus(1, 6, "{\"status\":\"DONE\"}")
                .andExpect(jsonPath("$.deadlineState").value("NONE"));
        changeStatus(1, 6, "{\"status\":\"DONE\"}").andExpect(status().isOk());
        mockMvc.perform(get("/api/teams/1/tasks"))
                .andExpect(jsonPath("$.summary.done").value(2));
    }

    @Test
    void invalidStatusChangeIsRejected() throws Exception {
        String[] invalid = {"{}", "{\"status\":null}", "{\"status\":\"X\"}", "{\"status\":1}"};
        for (String body : invalid) {
            changeStatus(1, 1, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        }
        String done = "{\"status\":\"DONE\"}";
        changeStatus(1, 999, done).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
        // 다른 팀의 업무 id
        changeStatus(1, 10, done).andExpect(status().isNotFound());
        changeStatus(2, 10, done).andExpect(status().isForbidden());
        changeStatus(99, 1, done).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/teams/1/tasks"))
                .andExpect(jsonPath("$.summary.done").value(2));
    }

    @Test
    void detailAndUpdateReplaceTaskButKeepStatus() throws Exception {
        mockMvc.perform(get("/api/teams/1/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("팀원 각자 3개씩 질문을 가져오기."))
                .andExpect(jsonPath("$.createdBy.name").value("김지우"));

        update(1, 1, "{\"title\":\" 바뀐 제목 \",\"description\":\"\",\"dueDate\":null,\"assigneeUserIds\":[3,3],\"status\":\"DONE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("바뀐 제목"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.deadlineState").value("NONE"))
                .andExpect(jsonPath("$.assignees.length()").value(1))
                .andExpect(jsonPath("$.assignees[0].userId").value(3));
    }

    @Test
    void invalidUpdateChangesNothing() throws Exception {
        String[] invalid = {
                "{}",
                "{\"title\":\"a\",\"description\":null,\"dueDate\":null,\"assigneeUserIds\":[]}",
                "{\"title\":\"a\",\"description\":\"\",\"assigneeUserIds\":[]}",
                "{\"title\":\"a\",\"description\":\"\",\"dueDate\":\"2100-01-01\",\"assigneeUserIds\":[]}",
                "{\"title\":\"a\",\"description\":\"\",\"dueDate\":null,\"assigneeUserIds\":[5]}"
        };
        for (String body : invalid) {
            update(1, 1, body).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get("/api/teams/1/tasks/1"))
                .andExpect(jsonPath("$.title").value("사용자 인터뷰 질문지 작성"))
                .andExpect(jsonPath("$.assignees.length()").value(1));
    }

    @Test
    void deletedTaskIsGone() throws Exception {
        mockMvc.perform(delete("/api/teams/1/tasks/2")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/teams/1/tasks/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
        mockMvc.perform(delete("/api/teams/1/tasks/2")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/teams/1/tasks")).andExpect(jsonPath("$.summary.total").value(8));
        // 다른 팀의 업무
        mockMvc.perform(get("/api/teams/1/tasks/10")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/teams/1/tasks/10")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/teams/2/tasks/10")).andExpect(status().isForbidden());
    }

    @Test
    void dashboardMatchesBoardAndSplitsSharedWork() throws Exception {
        mockMvc.perform(get("/api/teams/1/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(9))
                .andExpect(jsonPath("$.summary.done").value(2))
                .andExpect(jsonPath("$.summary.unassigned").value(2))
                .andExpect(jsonPath("$.workloads[0].load").value(2.1))
                .andExpect(jsonPath("$.workloads[1].load").value(2.3))
                .andExpect(jsonPath("$.workloads[2].load").value(1.1))
                .andExpect(jsonPath("$.workloads[3].load").value(1.6))
                .andExpect(jsonPath("$.attentionTasks.length()").value(3))
                .andExpect(jsonPath("$.attentionTasks[0].taskId").value(1))
                .andExpect(jsonPath("$.attentionTasks[0].deadlineState").value("LATE"));
        mockMvc.perform(get("/api/teams/2/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/teams/99/dashboard")).andExpect(status().isNotFound());
    }

    private ResultActions update(long teamId, long taskId, String body) throws Exception {
        return mockMvc.perform(put("/api/teams/{teamId}/tasks/{taskId}", teamId, taskId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions changeStatus(long teamId, long taskId, String body) throws Exception {
        return mockMvc.perform(patch("/api/teams/{teamId}/tasks/{taskId}/status", teamId, taskId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void memberListHasRolesAndNoEmail() throws Exception {
        mockMvc.perform(get("/api/teams/1/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(4))
                .andExpect(jsonPath("$.members[0].role").value("LEADER"))
                .andExpect(jsonPath("$.members[1].role").value("MEMBER"))
                .andExpect(jsonPath("$.members[0].email").doesNotExist());
        mockMvc.perform(get("/api/teams/2/members")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/teams/99/members")).andExpect(status().isNotFound());
    }

    @Test
    void corsAllowsOnlyLocalFrontend() throws Exception {
        mockMvc.perform(options("/api/teams/1/tasks")
                        .header("Origin", FRONT)
                        .header("Access-Control-Request-Method", "PATCH")
                        .header("Access-Control-Request-Headers", "Content-Type, Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONT));

        mockMvc.perform(get("/api/teams/1/tasks").header("Origin", "http://127.0.0.1:3000"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
