package com.example.bankcards.security.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthRequestDto {

  @NotBlank(message = "username cannot be blank")
  private String phone;

  @NotBlank(message = "password cannot be blank")
  private String password;
}