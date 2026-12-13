package com.vieir4ndo.vieir4ndostore.security;

import com.vieir4ndo.vieir4ndostore.user.domain.Role;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityUserTest {

    @Test
    void exposesUnderlyingUserData() {
        User user = User.builder()
                .username("alice")
                .password("encoded")
                .enabled(true)
                .roles(Set.of(Role.ROLE_USER, Role.ROLE_ADMIN))
                .build();

        SecurityUser securityUser = new SecurityUser(user);

        assertThat(securityUser.getUser()).isEqualTo(user);
        assertThat(securityUser.getUsername()).isEqualTo("alice");
        assertThat(securityUser.getPassword()).isEqualTo("encoded");
        assertThat(securityUser.isEnabled()).isTrue();
        assertThat(securityUser.isAccountNonExpired()).isTrue();
        assertThat(securityUser.isAccountNonLocked()).isTrue();
        assertThat(securityUser.isCredentialsNonExpired()).isTrue();
        assertThat(securityUser.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }

    @Test
    void reflectsDisabledUser() {
        User user = User.builder().username("bob").password("x").enabled(false).roles(Set.of(Role.ROLE_USER)).build();

        SecurityUser securityUser = new SecurityUser(user);

        assertThat(securityUser.isEnabled()).isFalse();
    }
}

