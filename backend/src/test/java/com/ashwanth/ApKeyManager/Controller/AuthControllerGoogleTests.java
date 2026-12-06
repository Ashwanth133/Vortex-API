package com.ashwanth.ApKeyManager.Controller;

import com.ashwanth.ApKeyManager.DTO.GoogleAuthRequest;
import com.ashwanth.ApKeyManager.Model.User;
import com.ashwanth.ApKeyManager.Service.AuthService;
import com.ashwanth.ApKeyManager.Service.JWTService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AuthControllerGoogleTests {

    private AuthService authService;
    private JWTService jwtService;
    private JwtDecoder firebaseJwtDecoder;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        jwtService = mock(JWTService.class);
        firebaseJwtDecoder = mock(JwtDecoder.class);
        controller = new AuthController(authService, jwtService, firebaseJwtDecoder);
    }

    @Test
    void exchangesVerifiedFirebaseIdentityForApplicationToken() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .claim("name", "Google User")
                .build();
        User user = new User("Google User", null, 0, "google@example.com");
        user.setId(42L);
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.loginWithGoogle("google@example.com")).thenReturn(user);
        when(jwtService.generateToken("google@example.com", 42L)).thenReturn("application-token");

        var response = controller.google(new GoogleAuthRequest("firebase-token", "login", null, null, null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(java.util.Map.class);
        verify(authService).loginWithGoogle("google@example.com");
        verify(jwtService).generateToken("google@example.com", 42L);
    }

    @Test
    void createsAccountWithNameAndAgeInSignupMode() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .build();
        User user = new User("New User", null, 25, "google@example.com");
        user.setId(42L);
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.registerWithGoogle("google@example.com", "New User", 25, "secret1")).thenReturn(user);
        when(jwtService.generateToken("google@example.com", 42L)).thenReturn("application-token");

        var response = controller.google(
                new GoogleAuthRequest("firebase-token", "register", " New User ", 25, "secret1", "secret1")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(authService).registerWithGoogle("google@example.com", "New User", 25, "secret1");
        verify(jwtService).generateToken("google@example.com", 42L);
    }

    @Test
    void signsInExistingAccountWhenRegistrationIsSelected() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .build();
        User user = new User("Existing User", null, 25, "google@example.com");
        user.setId(42L);
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.loginWithGoogle("google@example.com")).thenReturn(user);
        when(jwtService.generateToken("google@example.com", 42L)).thenReturn("application-token");

        var response = controller.google(
                new GoogleAuthRequest("firebase-token", "register", null, null, null, null)
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(authService).loginWithGoogle("google@example.com");
        verify(authService, never()).registerWithGoogle(anyString(), anyString(), anyInt(), anyString());
        verify(jwtService).generateToken("google@example.com", 42L);
    }

    @Test
    void requestsProfileForNewAccountDuringGoogleRegistration() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .build();
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.loginWithGoogle("google@example.com")).thenReturn(null);

        var response = controller.google(
                new GoogleAuthRequest("firebase-token", "register", null, null, null, null)
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) response.getBody()).get("status")).isEqualTo("profile_required");
        verifyNoInteractions(jwtService);
    }

    @Test
    void rejectsNewGoogleAccountWhenPasswordsDoNotMatch() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .build();
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.loginWithGoogle("google@example.com")).thenReturn(null);

        var response = controller.google(
                new GoogleAuthRequest("firebase-token", "register", "New User", 25, "secret1", "secret2")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(authService, never()).registerWithGoogle(anyString(), anyString(), anyInt(), anyString());
    }

    @Test
    void requestsRegistrationWhenGoogleLoginHasNoLocalAccount() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", true)
                .build();
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);
        when(authService.loginWithGoogle("google@example.com")).thenReturn(null);

        var response = controller.google(new GoogleAuthRequest("firebase-token", "login", null, null, null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) response.getBody()).get("status")).isEqualTo("registration_required");
        verifyNoInteractions(jwtService);
    }

    @Test
    void rejectsUnverifiedFirebaseEmail() {
        Jwt firebaseUser = Jwt.withTokenValue("firebase-token")
                .header("alg", "RS256")
                .claim("email", "google@example.com")
                .claim("email_verified", false)
                .build();
        when(firebaseJwtDecoder.decode("firebase-token")).thenReturn(firebaseUser);

        var response = controller.google(new GoogleAuthRequest("firebase-token", "login", null, null, null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(authService, jwtService);
    }

    @Test
    void rejectsInvalidFirebaseToken() {
        when(firebaseJwtDecoder.decode("invalid-token")).thenThrow(new BadJwtException("Invalid token"));

        var response = controller.google(new GoogleAuthRequest("invalid-token", "login", null, null, null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(authService, jwtService);
    }
}
