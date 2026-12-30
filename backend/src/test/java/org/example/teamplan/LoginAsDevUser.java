package org.example.teamplan;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.example.teamplan.service.TokenService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/** 업무 API 테스트의 모든 요청에 1번 회원(팀 1 팀장)의 토큰을 붙인다. DB에 샘플 회원이 있어야 한다. */
@TestConfiguration
class LoginAsDevUser {

    @Bean
    MockMvcBuilderCustomizer devUserToken(TokenService tokenService) {
        return builder -> builder.defaultRequest(
                get("/").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenService.issue(1L)));
    }
}
