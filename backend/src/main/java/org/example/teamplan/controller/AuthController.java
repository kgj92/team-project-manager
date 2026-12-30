package org.example.teamplan.controller;

import org.example.teamplan.dto.AuthResponse;
import org.example.teamplan.dto.LoginRequest;
import org.example.teamplan.dto.SignupRequest;
import org.example.teamplan.dto.MessageResponse;
import org.example.teamplan.dto.PasswordResetConfirmRequest;
import org.example.teamplan.dto.PasswordResetRequest;
import org.example.teamplan.service.AuthService;
import org.example.teamplan.service.PasswordResetService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/api/auth/password-reset/request")
    public ResponseEntity<MessageResponse> requestReset(@Valid @RequestBody PasswordResetRequest request) {
        return ResponseEntity.ok(passwordResetService.request(request));
    }

    @PostMapping("/api/auth/password-reset/confirm")
    public ResponseEntity<MessageResponse> confirmReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        return ResponseEntity.ok(passwordResetService.confirm(request));
    }

    @PostMapping("/api/auth/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
