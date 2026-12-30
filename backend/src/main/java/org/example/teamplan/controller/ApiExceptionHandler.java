package org.example.teamplan.controller;

import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.dto.ErrorResponse;
import org.example.teamplan.dto.FieldErrorResponse;
import org.example.teamplan.dto.TeamDeletionErrorResponse;
import org.example.teamplan.service.ApiException;
import org.example.teamplan.service.TeamDeletionConfirmException;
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
        return ResponseEntity.status(e.getStatusCode()).body(new ErrorResponse(code, messageOf(code), fieldErrors, null));
    }

    @ExceptionHandler(TeamDeletionConfirmException.class)
    public ResponseEntity<TeamDeletionErrorResponse> handleTeamDeletion(TeamDeletionConfirmException e) {
        String code = e.getReason();
        return ResponseEntity.status(e.getStatusCode())
                .body(new TeamDeletionErrorResponse(code, messageOf(code), e.getTeamsToDelete()));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException e) {
        String code = e.getReason();
        String message = messageOf(code);
        // 대기 시간이 없는 429는 초대 코드 입력 제한이다
        if (code.equals("TOO_MANY_ATTEMPTS") && e.getRetryAfterSeconds() == null) {
            message = "초대 코드 입력 실패가 많습니다. 1시간 안에 다시 시도할 수 없을 수 있습니다.";
        }
        return ResponseEntity.status(e.getStatusCode())
                .body(new ErrorResponse(code, message, e.getFieldErrors(), e.getRetryAfterSeconds()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleNotValid(MethodArgumentNotValidException e) {
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            fieldErrors.add(new FieldErrorResponse(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), fieldErrors, null));
    }

    /** 본문이 JSON이 아니거나 날짜 형식이 틀린 경우 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), null, null));
    }

    /** 경로의 teamId가 숫자가 아닌 경우 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(VALIDATION_FAILED, messageOf(VALIDATION_FAILED), null, null));
    }

    /** 오류 코드별 사용자 문구. 팀 정보는 담지 않는다 (architecture 5.3). */
    private String messageOf(String code) {
        if (code.equals("EMAIL_TAKEN")) {
            return "이미 가입된 이메일입니다.";
        }
        if (code.equals("INVALID_CREDENTIALS")) {
            return "이메일 또는 비밀번호가 올바르지 않습니다.";
        }
        if (code.equals("TOO_MANY_ATTEMPTS")) {
            return "로그인 시도가 너무 많습니다. 15분 뒤에 다시 시도해 주세요.";
        }
        if (code.equals("CURRENT_PASSWORD_MISMATCH")) {
            return "현재 비밀번호가 올바르지 않습니다.";
        }
        if (code.equals("TEAM_DELETION_CONFIRM_REQUIRED")) {
            return "혼자 남은 팀이 함께 삭제됩니다. 확인 후 다시 요청해 주세요.";
        }
        if (code.equals("INVITE_INVALID")) {
            return "유효하지 않은 초대 링크나 코드입니다. 팀장에게 새 초대를 요청하세요.";
        }
        if (code.equals("TEAM_FULL")) {
            return "팀 인원이 가득 찼습니다. 팀은 최대 30명입니다.";
        }
        if (code.equals("TEAM_LIMIT_REACHED")) {
            return "속한 팀은 최대 10개입니다.";
        }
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
