package com.vieir4ndo.vieir4ndostore.auth.service;

import com.vieir4ndo.vieir4ndostore.auth.dto.AuthResponse;
import com.vieir4ndo.vieir4ndostore.auth.dto.LoginRequest;
import com.vieir4ndo.vieir4ndostore.auth.dto.RegisterRequest;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.security.JwtService;
import com.vieir4ndo.vieir4ndostore.security.SecurityUser;
import com.vieir4ndo.vieir4ndostore.user.domain.Role;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException("Username already taken: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("Email already in use: " + request.email());
        }

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .enabled(true)
                .roles(Set.of(Role.ROLE_USER))
                .build();

        userRepository.save(user);

        SecurityUser securityUser = new SecurityUser(user);
        return AuthResponse.of(
                jwtService.generateAccessToken(securityUser),
                jwtService.generateRefreshToken(securityUser)
        );
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BusinessException("Invalid credentials"));

        SecurityUser securityUser = new SecurityUser(user);
        return AuthResponse.of(
                jwtService.generateAccessToken(securityUser),
                jwtService.generateRefreshToken(securityUser)
        );
    }
}

