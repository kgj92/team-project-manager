package org.example.teamplan.service;

import java.util.List;

import org.example.teamplan.dto.FieldErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import lombok.Getter;

/** 필드 오류나 대기 시간을 함께 알려야 하는 오류. 그 외에는 ResponseStatusException을 그대로 쓴다. */
@Getter
public class ApiException extends ResponseStatusException {

    private final List<FieldErrorResponse> fieldErrors;
    private final Long retryAfterSeconds;

    private final String userMessage;   // 오류 코드의 기본 문구 대신 쓸 문구. 없으면 null

    public ApiException(HttpStatus status, String code, String userMessage) {
        super(status, code);
        this.fieldErrors = null;
        this.retryAfterSeconds = null;
        this.userMessage = userMessage;
    }

    public ApiException(HttpStatus status, String code, List<FieldErrorResponse> fieldErrors, Long retryAfterSeconds) {
        super(status, code);
        this.userMessage = null;
        this.fieldErrors = fieldErrors;
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
