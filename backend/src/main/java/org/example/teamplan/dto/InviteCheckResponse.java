package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 초대 링크 확인 (api-spec A15). 팀 이름 외의 정보는 담지 않는다. */
@Getter
@AllArgsConstructor
public class InviteCheckResponse {

    private boolean valid;
    private String teamName;
}
