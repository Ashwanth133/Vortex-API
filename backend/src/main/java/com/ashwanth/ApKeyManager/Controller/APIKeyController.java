package com.ashwanth.ApKeyManager.Controller;

import com.ashwanth.ApKeyManager.Model.API;
import com.ashwanth.ApKeyManager.Repository.UserRepository;
import com.ashwanth.ApKeyManager.Service.APIKeyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class APIKeyController {
    private final APIKeyService apiKeyService;
    private final UserRepository userRepository;

    public APIKeyController(APIKeyService apiKeyService, UserRepository userRepository) {
        this.apiKeyService = apiKeyService;
        this.userRepository = userRepository;
    }

    private Long authenticatedUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        var user = userRepository.findByEmail(authentication.getName());
        return user == null ? null : user.getId();
    }

    @PostMapping("/generate-key")
    public ResponseEntity<?> generateKey(Authentication authentication, @RequestBody Map<String, String> body) {
        Long userId = authenticatedUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "unauthorized", "message", "Authentication required"));
        }

        API api = apiKeyService.generateKey(userId, body.get("keyName"));
        return ResponseEntity.ok(api);
    }

    @GetMapping("/keys")
    public ResponseEntity<?> getAllApi(Authentication authentication) {
        Long userId = authenticatedUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(apiKeyService.getAllKeys(userId));
    }

    @DeleteMapping("/keys/{id}")
    public ResponseEntity<?> deleteKey(@PathVariable Long id, Authentication authentication) {
        Long userId = authenticatedUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        apiKeyService.deleteKey(id, userId);
        return ResponseEntity.ok("Deletion Success");
    }
}
