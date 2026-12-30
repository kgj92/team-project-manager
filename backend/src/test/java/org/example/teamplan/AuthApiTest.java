package org.example.teamplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** 로컬 DB를 쓴다. 테스트마다 트랜잭션을 되돌리므로 만든 회원과 실패 기록은 남지 않는다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

    private static final String PASSWORD = "pass1234";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JwtEncoder jwtEncoder;
    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private MembershipRepository membershipRepository;
    @Value("${app.jwt.issuer}")
    private String issuer;

    private final String email = "auth-" + UUID.randomUUID() + "@example.com";

    @Test
    void signupStoresHashAndReturnsTokenWithoutTeamAccess() throws Exception {
        String body = signup(" 민준 ", email.toUpperCase(), PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("민준"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(2592000))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andReturn().getResponse().getContentAsString();

        User user = userRepository.findByEmail(email);
        assertTrue(user.getPasswordHash().startsWith("$2"));
        String token = JsonPath.read(body, "$.accessToken");
        assertEquals(String.valueOf(user.getId()), jwtDecoder.decode(token).getSubject());

        // 인증은 통과하지만 어느 팀에도 속하지 않는다
        boardWith(token).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
    }

    @Test
    void teamAccessFollowsMembershipInDatabase() throws Exception {
        String body = signup("민준", email, PASSWORD).andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        Long userId = userRepository.findByEmail(email).getId();
        boardWith(token).andExpect(status().isForbidden());

        Membership membership = membershipRepository.save(new Membership(null, 1L, userId, Instant.now()));
        boardWith(token).andExpect(status().isOk());
        mockMvc.perform(get("/api/teams/1/members").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.members[?(@.userId == " + userId + ")].name").value("민준"))
                .andExpect(jsonPath("$.members[?(@.userId == " + userId + ")].role").value("MEMBER"));

        membershipRepository.delete(membership);
        boardWith(token).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
    }

    @Test
    void meReturnsOnlyMyPublicFields() throws Exception {
        String body = signup("민준", email, PASSWORD).andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("민준"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidSignupIsRejected() throws Exception {
        signup("민준", email, "1234567").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
        signup("민준", email, "가".repeat(25)).andExpect(status().isBadRequest());
        signup("가".repeat(21), email, PASSWORD).andExpect(status().isBadRequest());
        signup("   ", email, PASSWORD).andExpect(status().isBadRequest());
        postJson("/api/auth/signup", "{\"name\":\"a\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD
                + "\",\"termsAccepted\":false,\"privacyAccepted\":true}").andExpect(status().isBadRequest());
        assertTrue(!userRepository.existsByEmail(email));

        signup("민준", email, PASSWORD).andExpect(status().isCreated());
        signup("다른", email.toUpperCase(), PASSWORD).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void loginSucceedsAndFailuresLockTheEmail() throws Exception {
        signup("민준", email, PASSWORD).andExpect(status().isCreated());
        login(" " + email.toUpperCase(), PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString());

        for (int i = 0; i < 5; i++) {
            login(email, "wrong-password").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
        login(email, PASSWORD).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
    }

    @Test
    void unknownEmailAndSampleUserGetTheSameResponse() throws Exception {
        login(email, PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login("serin@example.com", "!no-login").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void onlyValidTokensAreAccepted() throws Exception {
        mockMvc.perform(get("/api/teams/1/tasks")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

        Instant now = Instant.now();
        boardWith(token(jwtEncoder, claims(issuer, "1", now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isOk());

        boardWith("not-a-token").andExpect(status().isUnauthorized());
        // issuer 다름, 만료, exp 없음, sub 없음, 숫자가 아닌 sub, 없는 회원
        boardWith(token(jwtEncoder, claims("other", "1", now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isUnauthorized());
        boardWith(token(jwtEncoder, claims(issuer, "1", now.minusSeconds(7200)).expiresAt(now.minusSeconds(3600))))
                .andExpect(status().isUnauthorized());
        boardWith(token(jwtEncoder, claims(issuer, "1", now))).andExpect(status().isUnauthorized());
        boardWith(token(jwtEncoder, JwtClaimsSet.builder().issuer(issuer).issuedAt(now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isUnauthorized());
        boardWith(token(jwtEncoder, claims(issuer, "abc", now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isUnauthorized());
        boardWith(token(jwtEncoder, claims(issuer, "999999999", now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isUnauthorized());

        // 다른 키로 서명
        byte[] otherKey = Base64.getDecoder().decode("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        JwtEncoder otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(otherKey, "HmacSHA256")));
        boardWith(token(otherEncoder, claims(issuer, "1", now).expiresAt(now.plusSeconds(600))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsAuthorizationHeaderWithoutCredentials() throws Exception {
        mockMvc.perform(options("/api/teams/1/tasks")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    private JwtClaimsSet.Builder claims(String claimIssuer, String subject, Instant issuedAt) {
        return JwtClaimsSet.builder().issuer(claimIssuer).subject(subject).issuedAt(issuedAt);
    }

    private String token(JwtEncoder encoder, JwtClaimsSet.Builder claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    private ResultActions boardWith(String token) throws Exception {
        return mockMvc.perform(get("/api/teams/1/tasks").header("Authorization", "Bearer " + token));
    }

    private ResultActions signup(String name, String signupEmail, String password) throws Exception {
        return postJson("/api/auth/signup", "{\"name\":\"" + name + "\",\"email\":\"" + signupEmail
                + "\",\"password\":\"" + password + "\",\"termsAccepted\":true,\"privacyAccepted\":true}");
    }

    private ResultActions login(String loginEmail, String password) throws Exception {
        return postJson("/api/auth/login", "{\"email\":\"" + loginEmail + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
