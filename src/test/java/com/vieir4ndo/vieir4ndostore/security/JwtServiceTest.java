package com.vieir4ndo.vieir4ndostore.security;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;
    private JwtService shortLivedJwtService;

    @BeforeEach
    void setUp() {
        String secret = Base64.getEncoder().encodeToString("test-secret-key-for-jwt-unit-tests-32bytes!".getBytes());
        jwtService = new JwtService(secret, 3_600_000L, 86_400_000L);
        shortLivedJwtService = new JwtService(secret, -1_000L, 86_400_000L);
    }

    private UserDetails userDetails(String username) {
        return new UserDetails() {
            @Override
            public java.util.Collection<? extends org.springframework.security.core.GrantedAuthority> getAuthorities() {
                return java.util.List.of(() -> "ROLE_USER");
            }

            @Override
            public String getPassword() {
                return "password";
            }

            @Override
            public String getUsername() {
                return username;
            }
        };
    }

    @Test
    void generateAccessTokenContainsUsernameAndIsValid() {
        UserDetails user = userDetails("alice");
        String token = jwtService.generateAccessToken(user);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isTokenValid(token, user)).isTrue();
    }

    @Test
    void generateRefreshTokenContainsUsername() {
        UserDetails user = userDetails("alice");
        String token = jwtService.generateRefreshToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
    }

    @Test
    void tokenIsInvalidForDifferentUser() {
        UserDetails alice = userDetails("alice");
        UserDetails bob = userDetails("bob");
        String token = jwtService.generateAccessToken(alice);

        assertThat(jwtService.isTokenValid(token, bob)).isFalse();
    }

    @Test
    void expiredTokenThrowsExpiredJwtException() {
        UserDetails user = userDetails("alice");
        String token = shortLivedJwtService.generateAccessToken(user);

        assertThatThrownBy(() -> jwtService.isTokenValid(token, user))
                .isInstanceOf(ExpiredJwtException.class);
    }
}



