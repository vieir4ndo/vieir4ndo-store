package com.vieir4ndo.vieir4ndostore.user.service;

import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.user.domain.Role;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.dto.UserResponse;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .username("alice")
                .email("alice@example.com")
                .fullName("Alice Doe")
                .roles(Set.of(Role.ROLE_USER))
                .build();
        user.setId(1L);
    }

    @Test
    void getByIdReturnsUserResponse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.fullName()).isEqualTo("Alice Doe");
        assertThat(response.roles()).containsExactly("ROLE_USER");
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getByUsernameReturnsUserResponse() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        UserResponse response = userService.getByUsername("alice");

        assertThat(response.username()).isEqualTo("alice");
    }

    @Test
    void getByUsernameThrowsWhenNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getByUsername("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void toResponseMapsMultipleRoles() {
        user.setRoles(Set.of(Role.ROLE_USER, Role.ROLE_ADMIN));

        UserResponse response = userService.toResponse(user);

        assertThat(response.roles()).containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }
}

