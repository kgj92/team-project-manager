package org.example.teamplan.dto;

import java.util.Locale;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 가입 요청 (api-spec A1). 정해진 필드만 받으므로 역할이나 팀은 지정할 수 없다.
 * 이름 글자 수와 비밀번호 바이트 수는 AuthService에서 검사한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class SignupRequest {

    @NotBlank(message = "이름을 입력해 주세요.")
    private String name;

    @NotBlank(message = "이메일을 입력해 주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 255, message = "이메일은 255자 이내로 입력해 주세요.")
    private String email;

    @NotNull(message = "비밀번호를 입력해 주세요.")
    private String password;

    @NotNull(message = "이용약관에 동의해 주세요.")
    @AssertTrue(message = "이용약관에 동의해 주세요.")
    private Boolean termsAccepted;

    @NotNull(message = "개인정보 수집·이용에 동의해 주세요.")
    @AssertTrue(message = "개인정보 수집·이용에 동의해 주세요.")
    private Boolean privacyAccepted;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
