package com.hotel.service;

import com.hotel.dto.AuthResponse;
import com.hotel.dto.LoginRequest;
import com.hotel.dto.SignupRequest;
import com.hotel.exception.BusinessException;
import com.hotel.model.AuthSession;
import com.hotel.model.UserAccount;
import com.hotel.model.UserRole;
import com.hotel.repository.AuthSessionRepository;
import com.hotel.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordService passwordService;

    public AuthServiceImpl(
        UserRepository userRepository,
        AuthSessionRepository authSessionRepository,
        PasswordService passwordService
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.passwordService = passwordService;
    }

    @Override
    public AuthResponse signup(SignupRequest request, UserRole role) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("Email already registered.");
        }

        UserAccount user = new UserAccount();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.getPhone().trim());
        user.setRole(role);
        user.setPasswordHash(passwordService.hashPassword(request.getPassword()));
        user = userRepository.save(user);

        return createSession(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        UserAccount user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new BusinessException("Invalid email or password."));
        if (!passwordService.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Invalid email or password.");
        }
        return createSession(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthContext requireAuth(String authorizationHeader) {
        String token = extractToken(authorizationHeader);
        authSessionRepository.deleteByExpiresAtBefore(LocalDateTime.now());
        AuthSession session = authSessionRepository.findByToken(token)
            .orElseThrow(() -> new BusinessException("Unauthorized. Please login."));
        if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Session expired. Please login again.");
        }
        return new AuthContext(session.getUser().getId(), session.getUser().getRole());
    }

    @Override
    public void requireAdmin(String authorizationHeader) {
        AuthContext authContext = requireAuth(authorizationHeader);
        if (!authContext.isAdmin()) {
            throw new BusinessException("Admin access is required for this action.");
        }
    }

    private AuthResponse createSession(UserAccount user) {
        authSessionRepository.deleteByUserId(user.getId());
        AuthSession session = new AuthSession();
        session.setToken(UUID.randomUUID() + "-" + user.getId());
        session.setUser(user);
        session.setExpiresAt(LocalDateTime.now().plusDays(7));
        session = authSessionRepository.save(session);

        AuthResponse response = new AuthResponse();
        response.setToken(session.getToken());
        response.setUserId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        return response;
    }

    private String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new BusinessException("Authorization token missing.");
        }
        String prefix = "Bearer ";
        if (!authorizationHeader.startsWith(prefix)) {
            throw new BusinessException("Authorization format must be: Bearer <token>.");
        }
        return authorizationHeader.substring(prefix.length()).trim();
    }
}
