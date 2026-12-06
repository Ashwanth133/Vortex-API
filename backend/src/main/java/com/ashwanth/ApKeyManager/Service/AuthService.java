package com.ashwanth.ApKeyManager.Service;

import com.ashwanth.ApKeyManager.DTO.LoginDTO;
import com.ashwanth.ApKeyManager.DTO.RegisterDTO;
import com.ashwanth.ApKeyManager.DTO.UserDTO;
import com.ashwanth.ApKeyManager.Model.User;
import com.ashwanth.ApKeyManager.Repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User Login(LoginDTO loginDTO) {
        User dbUser = userRepository.findByEmail(loginDTO.getEmail());
        if (dbUser == null || dbUser.getPassword() == null) {
            return null;
        }

        boolean matches = passwordEncoder.matches(loginDTO.getPassword(), dbUser.getPassword());

        // Upgrade existing plaintext passwords to BCrypt after a successful login.
        if (!matches && loginDTO.getPassword().equals(dbUser.getPassword())) {
            matches = true;
            dbUser.setPassword(passwordEncoder.encode(loginDTO.getPassword()));
            userRepository.save(dbUser);
        }

        return matches ? dbUser : null;
    }

    public UserDTO getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return new UserDTO(user.getId(), user.getEmail(), user.getName(), user.getAge());
    }

    public UserDTO getCurrentUser(String email) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return new UserDTO(user.getId(), user.getEmail(), user.getName(), user.getAge());
    }

    public User Register(RegisterDTO registerDTO) {
        if (userRepository.findByEmail(registerDTO.getEmail()) != null) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User();
        user.setEmail(registerDTO.getEmail());
        user.setPassword(passwordEncoder.encode(registerDTO.getPassword()));
        user.setAge(registerDTO.getAge());
        return userRepository.save(user);
    }

    public User loginWithGoogle(String email) {
        return userRepository.findByEmail(email);
    }

    public User registerWithGoogle(String email, String name, int age, String password) {
        User existing = userRepository.findByEmail(email);
        if (existing != null) {
            return existing;
        }

        User user = new User(name, passwordEncoder.encode(password), age, email);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            User existingAfterConflict = userRepository.findByEmail(email);
            if (existingAfterConflict != null) {
                return existingAfterConflict;
            }
            throw ex;
        }
    }

    public User setName(Long userId, String name) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        user.setName(name);
        return userRepository.save(user);
    }

    public User getUserById(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId).orElse(null);
    }
}
