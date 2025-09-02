package com.example.bankcards.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CreateUserRequestDto {
    @NotBlank(message = "expirationDate cannot be empty")
    private String name;

    @NotBlank(message = "phone cannot be empty")
    private String phone;

    @NotBlank(message = "password cannot be empty")
    private String password;

    @NotBlank(message = "role cannot be empty")
    private String role;
}