package org.example.teamplan.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 코드로 참여 요청 (api-spec A14). 형식이 틀린 코드는 없는 코드와 똑같이 처리한다. */
@Getter
@Setter
@NoArgsConstructor
public class JoinByCodeRequest {

    @NotBlank(message = "초대 코드를 입력해 주세요.")
    private String code;
}
