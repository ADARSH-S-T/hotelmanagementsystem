package com.hotel.service;

import com.hotel.dto.AuthResponse;
import com.hotel.dto.LoginRequest;
import com.hotel.dto.SignupRequest;
import com.hotel.model.UserRole;

public interface AuthService {
    AuthResponse signup(SignupRequest request, UserRole role);
    AuthResponse login(LoginRequest request);
    AuthContext requireAuth(String authorizationHeader);
    void requireAdmin(String authorizationHeader);
}
