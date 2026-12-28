package org.example.teamplan.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 상태 변경 요청 (api-spec A27). enum으로 받으면 숫자도 통과하므로 문자열로 받아 값을 확인한다. */
@Getter
@Setter
@NoArgsConstructor
public class TaskStatusRequest {

    @NotNull(message = "상태를 선택해 주세요.")
    @Pattern(regexp = "TODO|IN_PROGRESS|DONE", message = "허용되지 않는 상태입니다.")
    private String status;
}
