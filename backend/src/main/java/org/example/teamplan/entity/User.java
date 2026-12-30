package org.example.teamplan.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 회원 (erd.md users). 로그인 정보와 동의 시각은 인증 단계에서 값을 채운다. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 20)
    private String name;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** 마지막으로 비밀번호를 바꾼 시각. 바꾼 적이 없으면 null이다. 이 값이 다른 토큰은 거부한다. */
    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    @Column(name = "terms_accepted_at", nullable = false)
    private Instant termsAcceptedAt;

    @Column(name = "privacy_accepted_at", nullable = false)
    private Instant privacyAcceptedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** 가입. 동의 시각과 생성 시각은 가입 시각이다. */
    public User(String name, String email, String passwordHash, Instant now) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.termsAcceptedAt = now;
        this.privacyAcceptedAt = now;
        this.createdAt = now;
    }

    public void changeName(String name) {
        this.name = name;
    }

    public void changePassword(String passwordHash, Instant now) {
        this.passwordHash = passwordHash;
        // DB와 토큰의 값이 정확히 같도록 밀리초까지만 남긴다
        this.passwordChangedAt = now.truncatedTo(ChronoUnit.MILLIS);
    }

    /** 토큰에 담아 비교하는 값 */
    public long passwordVersion() {
        if (passwordChangedAt == null) {
            return 0;
        }
        return passwordChangedAt.toEpochMilli();
    }

    public User(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }
}
