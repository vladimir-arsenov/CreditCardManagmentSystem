package com.example.bankcards.service;

import com.example.bankcards.dto.user.CreateUserRequestDto;
import com.example.bankcards.dto.user.UpdateUserRequestDto;
import com.example.bankcards.dto.user.UserResponseDto;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.UserRole;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    public UserResponseDto createUser(CreateUserRequestDto req) {
        log.info("Creating new user with phone=***{} (masked)",
                req.getPhone().substring(Math.max(0, req.getPhone().length() - 2)));

        var user = User.builder()
                .name(req.getName())
                .phone(req.getPhone())
                .password(passwordEncoder.encode(req.getPassword()))
                .cards(new ArrayList<>())
                .build();
        try {
            user.setRole(UserRole.valueOf(req.getRole()));
        } catch (IllegalArgumentException e) {
            log.warn("Invalid role provided: {}", req.getRole());
            throw new IllegalArgumentException("No such user role");
        }
        var saved = userRepository.save(user);

        log.info("User created with id={} and role={}", user.getId(), user.getRole());

        return toDto(saved);
    }

    public UserResponseDto getUser(Long id) {
        log.debug("Fetching user with id={}", id);

        return toDto(getOrThrow(id));
    }

    public UserResponseDto updateUser(Long id, UpdateUserRequestDto req) {
        log.info("Updating user with id={}", id);

        var user = getOrThrow(id);

        user.setRole(UserRole.valueOf(req.getRole()));
        user.setName(req.getName());
        user.setPhone(req.getPhone());

        var updated = userRepository.save(user);
        log.info("User updated with id={} and new role={}", updated.getId(), updated.getRole());

        return toDto(updated);
    }

    public void deleteUser(Long id) {
        log.info("Deleting user with id={}", id);

        if (!userRepository.existsById(id)) {
            throw new EntityNotFoundException("User not found");
        }
        userRepository.deleteById(id);
        log.info("User with id={} deleted", id);
    }

    public List<UserResponseDto> getAllUsers() {
        log.debug("Fetching all users");

        return userRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    private UserResponseDto toDto(User u) {
        return new UserResponseDto(
                u.getId(),
                u.getUsername(),
                u.getRole().name()
        );
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User with id %d not found".formatted(id)));
    }
}
