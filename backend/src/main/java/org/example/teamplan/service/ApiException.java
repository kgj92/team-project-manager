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

    public ApiException(HttpStatus status, String code, List<FieldErrorResponse> fieldErrors, Long retryAfterSeconds) {
        super(status, code);
        this.fieldErrors = fieldErrors;
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
