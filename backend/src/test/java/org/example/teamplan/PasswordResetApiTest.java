package org.example.teamplan;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.example.teamplan.service.MailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class PasswordResetApiTest extends ApiTestSupport {

    @MockitoBean
    private MailService mailService;

    @Test
    void linkChangesPasswordOnceAndRevokesOldTokens() throws Exception {
        Member member = signup("회원");
        request(member.email().toUpperCase()).andExpect(status().isOk());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendPasswordReset(eq(member.email()), captor.capture());
        String token = captor.getValue();

        confirm(token, "short").andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        confirm(token, "newpass123").andExpect(status().isOk());
        confirm(token, "newpass456").andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID"));
        send(get("/api/me"), member.token(), "").andExpect(status().isUnauthorized());
        send(post("/api/auth/login"), null, "{\"email\":\"" + member.email() + "\",\"password\":\"newpass123\"}")
                .andExpect(status().isOk());
    }

    @Test
    void unknownEmailLooksTheSameAndRequestsAreLimited() throws Exception {
        String email = "nobody-" + System.nanoTime() + "@example.com";
        for (int i = 0; i < 3; i++) {
            request(email).andExpect(status().isOk());
        }
        request(email).andExpect(status().isTooManyRequests());
        verify(mailService, never()).sendPasswordReset(anyString(), anyString());
        confirm("not-a-token", "newpass123").andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID"));
    }

    private ResultActions request(String email) throws Exception {
        return send(post("/api/auth/password-reset/request"), null, "{\"email\":\"" + email + "\"}");
    }

    private ResultActions confirm(String token, String password) throws Exception {
        return send(post("/api/auth/password-reset/confirm"), null,
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}");
    }
}
