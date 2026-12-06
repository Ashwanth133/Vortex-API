package com.ashwanth.ApKeyManager.Controller;

import com.ashwanth.ApKeyManager.DTO.LoginDTO;
import com.ashwanth.ApKeyManager.DTO.GoogleAuthRequest;
import com.ashwanth.ApKeyManager.DTO.NameDTO;
import com.ashwanth.ApKeyManager.DTO.RegisterDTO;
import com.ashwanth.ApKeyManager.DTO.UserDTO;
import com.ashwanth.ApKeyManager.Model.User;
import com.ashwanth.ApKeyManager.Service.AuthService;
import com.ashwanth.ApKeyManager.Service.JWTService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JWTService jwtService;
    private final JwtDecoder firebaseJwtDecoder;

    public AuthController(AuthService authService, JWTService jwtService, JwtDecoder firebaseJwtDecoder) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.firebaseJwtDecoder = firebaseJwtDecoder;
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserDTO user = authService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(user);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginDTO loginDTO) {
        User user = authService.Login(loginDTO);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getId());
        return ResponseEntity.ok(Map.of("token", token, "user", user));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterDTO registerDTO) {
        try {
            User user = authService.Register(registerDTO);
            String token = jwtService.generateToken(user.getEmail(), user.getId());
            return ResponseEntity.ok(Map.of("token", token, "user", user));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ex.getMessage());
        }
    }

    @PostMapping("/google")
    public ResponseEntity<?> google(@RequestBody GoogleAuthRequest request) {
        if (request == null || request.idToken() == null || request.idToken().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "invalid_google_token"));
        }
        if (!"login".equals(request.mode()) && !"register".equals(request.mode())) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_google_auth_mode"));
        }

        try {
            Jwt firebaseUser = firebaseJwtDecoder.decode(request.idToken());
            String email = firebaseUser.getClaimAsString("email");
            if (!Boolean.TRUE.equals(firebaseUser.getClaimAsBoolean("email_verified"))
                    || email == null || email.isBlank()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "verified_google_email_required"));
            }

            User user;
            if ("login".equals(request.mode())) {
                user = authService.loginWithGoogle(email);
                if (user == null) {
                    return ResponseEntity.ok(Map.of(
                            "status", "registration_required",
                            "message", "No account found for this Google account. Please sign up first."
                    ));
                }
            } else {
                user = authService.loginWithGoogle(email);
                if (user != null) {
                    String token = jwtService.generateToken(user.getEmail(), user.getId());
                    return ResponseEntity.ok(Map.of("token", token, "user", user));
                }
                if (request.name() == null && request.age() == null) {
                    return ResponseEntity.ok(Map.of(
                            "status", "profile_required",
                            "message", "A name, age, and password are required to create a new account."
                    ));
                }
                if (request.name() == null || request.name().isBlank()
                        || request.age() == null || request.age() < 1 || request.age() >= 100
                        || request.password() == null || request.password().length() < 6
                        || !request.password().equals(request.confirmPassword())) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "error", "invalid_profile",
                            "message", "A name, valid age, and matching password of at least 6 characters are required to sign up."
                    ));
                }
                try {
                    user = authService.registerWithGoogle(
                            email, request.name().trim(), request.age(), request.password()
                    );
                } catch (IllegalArgumentException ex) {
                    return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                            "error", "account_already_exists",
                            "message", ex.getMessage()
                    ));
                }
            }

            String token = jwtService.generateToken(user.getEmail(), user.getId());
            return ResponseEntity.ok(Map.of("token", token, "user", user));
        } catch (JwtException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "invalid_google_token"));
        }
    }

    @PostMapping("/set-name")
    public ResponseEntity<?> setName(@RequestBody NameDTO nameDTO, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserDTO current = authService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(authService.setName(current.getId(), nameDTO.getName()));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }
}
