package org.example.teamplan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 비밀번호 재설정 완료 (api-spec A5). */
@Getter
@Setter
@NoArgsConstructor
public class PasswordResetConfirmRequest {

    @NotNull(message = "재설정 링크가 필요합니다.")
    private String token;

    @NotNull(message = "새 비밀번호를 입력해 주세요.")
    private String newPassword;
}
