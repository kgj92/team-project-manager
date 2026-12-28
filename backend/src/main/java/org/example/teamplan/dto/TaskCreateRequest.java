package org.example.teamplan.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 업무 등록 요청 (api-spec A25).
 * 여기서는 형식과 길이만 확인한다. 공백 정리 후 글자 수, 마감일 범위, 담당자가 팀 멤버인지는
 * TaskService.createTask에서 검사한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class TaskCreateRequest {

    @NotBlank(message = "제목을 입력해 주세요.")
    @Size(max = 100, message = "제목은 100자 이내로 입력해 주세요.")
    private String title;

    @Size(max = 2000, message = "설명은 2,000자 이내로 입력해 주세요.")
    private String description;

    private LocalDate dueDate;

    @Size(max = 30, message = "담당자는 30명까지 지정할 수 있습니다.")
    private List<Long> assigneeUserIds;
}
