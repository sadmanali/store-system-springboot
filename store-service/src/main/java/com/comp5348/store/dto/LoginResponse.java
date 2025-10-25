package com.comp5348.store.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LoginResponse {
    
    private Long userId;
    private String username;
    private String message;
    private boolean success;
    
    // Custom constructor
    public LoginResponse(Long userId, String username, String message, boolean success) {
        this.userId = userId;
        this.username = username;
        this.message = message;
        this.success = success;
    }
    
    public static LoginResponse success(Long userId, String username) {
        return new LoginResponse(userId, username, "Login successful", true);
    }
    
    public static LoginResponse failure(String message) {
        return new LoginResponse(null, null, message, false);
    }
}