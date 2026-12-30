package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 가입·로그인 응답. api-spec의 User 객체에 토큰 세 필드를 더한다. */
@Getter
@AllArgsConstructor
public class AuthResponse {

    private Long userId;
    private String name;
    private String email;
    private String accessToken;
    private String tokenType;
    private long expiresIn;   // 초
}
