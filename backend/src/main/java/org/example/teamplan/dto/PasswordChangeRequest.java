package org.example.teamplan.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 비밀번호 변경 요청 (api-spec A8). */
@Getter
@Setter
@NoArgsConstructor
public class PasswordChangeRequest {

    @NotEmpty(message = "현재 비밀번호를 입력해 주세요.")
    private String currentPassword;

    @NotNull(message = "새 비밀번호를 입력해 주세요.")
    private String newPassword;
}
