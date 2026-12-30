package org.example.teamplan.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.example.teamplan.entity.User;
import org.example.teamplan.repository.UserRepository;
import org.example.teamplan.service.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** HS256 서명 키와 발급·검증기. 키 값은 로그나 응답에 남기지 않는다. */
@Configuration
public class JwtConfig {

    private static final int MIN_KEY_BYTES = 32;

    private final SecretKey secretKey;

    public JwtConfig(@Value("${app.jwt.secret}") String base64Secret) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64Secret);
        } catch (IllegalArgumentException e) {
            // 원래 예외 메시지에는 키의 일부 문자가 들어가므로 넘기지 않는다
            throw new IllegalStateException("app.jwt.secret은 Base64 문자열이어야 합니다.");
        }
        if (key.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("app.jwt.secret은 32바이트 이상이어야 합니다.");
        }
        this.secretKey = new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
    }

    /** 서명(HS256), issuer, exp, 필수 클레임, sub의 회원 존재, 비밀번호를 바꾸기 전의 토큰인지를 확인한다. */
    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.issuer}") String issuer, UserRepository userRepository) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // 기본 검증기는 issuer와 만료 시각을 보지만 exp가 아예 없는 토큰은 통과시키므로 직접 요구한다
        OAuth2TokenValidator<Jwt> requiredClaims = jwt -> {
            if (jwt.getExpiresAt() == null || jwt.getIssuedAt() == null || !matchesUser(jwt, userRepository)) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), requiredClaims));
        return decoder;
    }

    private boolean matchesUser(Jwt jwt, UserRepository userRepository) {
        String subject = jwt.getSubject();
        if (subject == null || !subject.matches("[1-9][0-9]{0,17}")) {
            return false;
        }
        User user = userRepository.findById(Long.valueOf(subject)).orElse(null);
        if (user == null) {
            return false;
        }
        long version = 0;
        if (jwt.getClaims().get(TokenService.PASSWORD_VERSION) instanceof Number number) {
            version = number.longValue();
        }
        return version == user.passwordVersion();
    }
}
