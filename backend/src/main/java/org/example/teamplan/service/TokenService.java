package org.example.teamplan.service;

import java.time.Duration;
import java.time.Instant;

import org.example.teamplan.entity.User;
import org.example.teamplan.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import lombok.Getter;

/** 액세스 토큰 발급. 토큰에는 회원 ID(sub) 외의 개인정보나 권한을 넣지 않는다. */
@Service
public class TokenService {

    /** 발급 당시의 비밀번호 변경 시각 */
    public static final String PASSWORD_VERSION = "pwdAt";

    private final JwtEncoder jwtEncoder;
    private final UserRepository userRepository;
    private final String issuer;

    @Getter
    private final Duration expiresIn;

    public TokenService(JwtEncoder jwtEncoder,
                        UserRepository userRepository,
                        @Value("${app.jwt.issuer}") String issuer,
                        @Value("${app.jwt.expires-in}") Duration expiresIn) {
        this.jwtEncoder = jwtEncoder;
        this.userRepository = userRepository;
        this.issuer = issuer;
        this.expiresIn = expiresIn;
    }

    public String issue(Long userId) {
        Instant now = Instant.now();
        User user = userRepository.findById(userId).orElseThrow();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiresAt(now.plus(expiresIn))
                .claim(PASSWORD_VERSION, user.passwordVersion())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
