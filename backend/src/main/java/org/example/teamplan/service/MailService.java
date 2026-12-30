package org.example.teamplan.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

/**
 * 메일 발송 (architecture 8.3). 로컬에서는 보내지 않고 재설정 링크를 서버 로그에 출력한다.
 * 운영 SMTP 발송은 발송 수단을 정한 뒤 추가한다(architecture 9-11).
 */
@Slf4j
@Service
public class MailService {

    private final String frontendUrl;

    public MailService(@Value("${app.cors.allowed-origin}") String frontendUrl) {
        this.frontendUrl = frontendUrl;
    }

    public void sendPasswordReset(String email, String token) {
        log.info("[로컬 메일] 비밀번호 재설정 링크 ({}): {}/reset?token={}", email, frontendUrl, token);
    }
}
