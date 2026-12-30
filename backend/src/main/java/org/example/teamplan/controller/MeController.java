package org.example.teamplan.controller;

import org.example.teamplan.dto.AuthResponse;
import org.example.teamplan.dto.NameChangeRequest;
import org.example.teamplan.dto.PasswordChangeRequest;
import org.example.teamplan.dto.UserResponse;
import org.example.teamplan.service.AuthService;
import org.example.teamplan.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;
    private final AuthService authService;

    @GetMapping("/api/me")
    public ResponseEntity<UserResponse> getMe(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(userService.getMe(userIdOf(jwt)));
    }

    @PatchMapping("/api/me")
    public ResponseEntity<UserResponse> changeName(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody NameChangeRequest request) {
        return ResponseEntity.ok(userService.changeName(userIdOf(jwt), request));
    }

    @PutMapping("/api/me/password")
    public ResponseEntity<AuthResponse> changePassword(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody PasswordChangeRequest request) {
        return ResponseEntity.ok(authService.changePassword(userIdOf(jwt), request));
    }

    @DeleteMapping("/api/me")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(defaultValue = "false") boolean confirmTeamDeletion) {
        userService.deleteAccount(userIdOf(jwt), confirmTeamDeletion);
        return ResponseEntity.noContent().build();
    }

    private Long userIdOf(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
