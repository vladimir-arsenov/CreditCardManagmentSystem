package com.example.bankcards.security;

import com.example.bankcards.security.dto.AuthRequestDto;
import com.example.bankcards.security.dto.AuthResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Slf4j
@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponseDto authenticate(AuthRequestDto request) {
        var username = request.getPhone();

        log.info("Authenticating user with username: {}", username);

        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, request.getPassword()));

        log.debug("Authentication successful for username: {}", username);

        var jwtToken = jwtService.generateToken(username);

        log.debug("JWT token generated for user: {}", username);

        return new AuthResponseDto(jwtToken);
    }
}