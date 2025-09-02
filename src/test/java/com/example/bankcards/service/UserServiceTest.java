package com.example.bankcards.service;

import com.example.bankcards.dto.user.CreateUserRequestDto;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.UserRole;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createUser_shouldSaveAndReturnDto() {
        var req = new CreateUserRequestDto("TestUser", "12345", "pwd", "USER");
        var saved = User.builder()
                .id(1L).name("TestUser").phone("12345").password("pwd").role(UserRole.USER).build();
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenReturn(saved);

        var result = userService.createUser(req);

        assertEquals(1L, result.getId());
        assertEquals("12345", result.getPhone());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_invalidRole_shouldThrowIllegalArgumentException() {
        var req = new CreateUserRequestDto("Bob", "999", "pwd", "INVALID");

        assertThatThrownBy(() -> userService.createUser(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No such user role");
    }

    @Test
    void getUser_validId_shouldReturnUser() {
        var user = User.builder().id(1L).name("Test").phone("100").role(UserRole.USER).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        var result = userService.getUser(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getUser_invalidId_shouldThrowEntityNotFoundException() {
        when(userRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("User with id 99 not found");
    }

    @Test
    void deleteUser_existing_shouldDelete() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteUser_notExisting_shouldThrowEntityNotFoundException() {
        when(userRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
