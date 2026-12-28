package org.example.teamplan.controller;

import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.dto.ErrorResponse;
import org.example.teamplan.dto.FieldErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

/**
 * 공통 오류 응답 (api-spec 1.1). Service는 ResponseStatusException의 reason에 오류 code를 담아 던지고,
 * 여기서 { code, message, fieldErrors } 형식으로 바꾼다.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String VALIDATION_FAILED = "VALIDATION_FAILED";

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException e) {
        String code = e.getReason();
        if (code == null) {
            code = "ERROR";
        }
        List<FieldErrorResponse> fieldErrors = null;
        if (code.equals("ASSIGNEE_NOT_MEMBER")) {
            fieldErrors = new ArrayList<>();
            fieldErrors.add(new FieldErrorResponse("assigneeUserIds", messageOf(code)));
        }
        return ResponseEntity.status(e.getStatusCode()).body(new ErrorResponse(code, messageOf(code), fieldErrors));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleNotValid(MethodArgumentNotValidException e) {
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            fieldErrors.add(new FieldErrorResponse(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), fieldErrors));
    }

    /** 본문이 JSON이 아니거나 날짜 형식이 틀린 경우 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), null));
    }

    /** 경로의 teamId가 숫자가 아닌 경우 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), null));
    }

    /** 오류 코드별 사용자 문구. 팀 정보는 담지 않는다 (architecture 5.3). */
    private String messageOf(String code) {
        if (code.equals("TEAM_NOT_FOUND")) {
            return "팀을 찾을 수 없습니다.";
        }
        if (code.equals("NOT_A_MEMBER")) {
            return "이 팀에 접근할 수 없습니다.";
        }
        if (code.equals("TASK_NOT_FOUND")) {
            return "이미 삭제된 업무입니다.";
        }
        if (code.equals("ASSIGNEE_NOT_MEMBER")) {
            return "이 팀의 멤버만 담당자로 지정할 수 있습니다.";
        }
        if (code.equals(VALIDATION_FAILED)) {
            return "입력값을 확인해 주세요.";
        }
        return "요청을 처리할 수 없습니다.";
    }
}
