package org.example.teamplan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 팀장 위임 요청 (api-spec A21). */
@Getter
@Setter
@NoArgsConstructor
public class LeaderChangeRequest {

    @NotNull(message = "새 팀장을 선택해 주세요.")
    private Long userId;
}
