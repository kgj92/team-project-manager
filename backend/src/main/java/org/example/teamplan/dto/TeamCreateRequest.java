package org.example.teamplan.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 팀 생성 요청 (api-spec A11). 글자 수는 TeamService에서 검사한다. */
@Getter
@Setter
@NoArgsConstructor
public class TeamCreateRequest {

    @NotBlank(message = "팀 이름을 입력해 주세요.")
    private String name;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
