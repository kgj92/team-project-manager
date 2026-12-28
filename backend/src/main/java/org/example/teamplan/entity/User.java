package org.example.teamplan.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 회원 (erd.md users). 로그인 정보(비밀번호, 약관 동의)는 인증 단계에서 추가한다. */
@Getter
@NoArgsConstructor
public class User {

    private Long id;
    private String name;
    private String email;

    public User(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }
}
