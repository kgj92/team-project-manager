package org.example.teamplan.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 공통 오류 응답 (api-spec 1.1). fieldErrors는 VALIDATION_FAILED 등 필요할 때만 담는다. */
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private String code;
    private String message;
    private List<FieldErrorResponse> fieldErrors;
    private Long retryAfterSeconds;   // 429에서만
}
