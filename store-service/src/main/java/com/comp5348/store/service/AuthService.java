package com.comp5348.store.service;

import com.comp5348.store.dto.LoginRequest;
import com.comp5348.store.dto.LoginResponse;
import com.comp5348.store.entity.User;
import com.comp5348.store.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    
    public AuthService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }
    
    public LoginResponse login(LoginRequest request) {
        log.info("Login attempt for username: {}", request.getUsername());
        
        Optional<User> userOpt = userRepository.findByUsername(request.getUsername());
        
        if (userOpt.isEmpty()) {
            log.warn("Login failed: User not found - {}", request.getUsername());
            return LoginResponse.failure("Invalid username or password");
        }
        
        User user = userOpt.get();
        
        // DEBUG LOGS
        log.info("User found: {}", user.getUsername());
        log.info("Password from request: {}", request.getPassword());
        log.info("Password hash from DB: {}", user.getPasswordHash());
        log.info("BCrypt encoder exists: {}", (passwordEncoder != null));
        
        boolean matches = passwordEncoder.matches(request.getPassword(), user.getPasswordHash());
        log.info("Password matches: {}", matches);
        
        if (!matches) {
            log.warn("Login failed: Invalid password for user - {}", request.getUsername());
            return LoginResponse.failure("Invalid username or password");
        }
        
        log.info("Login successful for user: {}", user.getUsername());
        return LoginResponse.success(user.getId(), user.getUsername());
    }
}