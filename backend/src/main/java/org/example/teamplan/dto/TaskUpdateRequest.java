package org.example.teamplan.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 업무 수정 요청 (api-spec A26). 전체 교체이므로 모든 항목이 필요하다. 상태는 받지 않는다(A27). */
@Getter
@Setter
@NoArgsConstructor
public class TaskUpdateRequest {

    @NotBlank(message = "제목을 입력해 주세요.")
    @Size(max = 100, message = "제목은 100자 이내로 입력해 주세요.")
    private String title;

    @NotNull(message = "설명 항목이 필요합니다.")
    @Size(max = 2000, message = "설명은 2,000자 이내로 입력해 주세요.")
    private String description;

    private LocalDate dueDate;

    // dueDate는 null(마감일 비움)과 생략을 구분해야 해서 값이 왔는지 따로 기록한다.
    @Setter(AccessLevel.NONE)
    private boolean dueDateProvided;

    @NotNull(message = "담당자 항목이 필요합니다.")
    @Size(max = 30, message = "담당자는 30명까지 지정할 수 있습니다.")
    private List<Long> assigneeUserIds;

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
        this.dueDateProvided = true;
    }

    @AssertTrue(message = "마감일 항목이 필요합니다.")
    public boolean isDueDateIncluded() {
        return dueDateProvided;
    }
}
