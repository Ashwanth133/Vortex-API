package com.ashwanth.ApKeyManager.Service;

import com.ashwanth.ApKeyManager.Model.User;
import com.ashwanth.ApKeyManager.Repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceGoogleTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void storesNewGoogleAccountWithEncodedSignupPassword() {
        when(userRepository.findByEmail("google@example.com")).thenReturn(null);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-random-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = authService.registerWithGoogle("google@example.com", "Google User", 25, "secret1");

        assertThat(user.getPassword()).isEqualTo("encoded-random-password");
        assertThat(user.getAge()).isEqualTo(25);
        verify(passwordEncoder).encode("secret1");
    }
}
