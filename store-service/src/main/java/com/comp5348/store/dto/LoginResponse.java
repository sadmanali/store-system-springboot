package com.comp5348.store.dto;

public class LoginResponse {
    
    private Long userId;
    private String username;
    private String message;
    private boolean success;
    
    // Constructor
    public LoginResponse() {}
    
    public LoginResponse(Long userId, String username, String message, boolean success) {
        this.userId = userId;
        this.username = username;
        this.message = message;
        this.success = success;
    }
    
    // Static factory methods
    public static LoginResponse success(Long userId, String username) {
        return new LoginResponse(userId, username, "Login successful", true);
    }
    
    public static LoginResponse failure(String message) {
        return new LoginResponse(null, null, message, false);
    }
    
    // Getters and Setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
}