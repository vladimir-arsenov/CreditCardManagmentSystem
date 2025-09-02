package com.example.bankcards.dto.card;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import java.time.LocalDate;

@Data
@AllArgsConstructor
public class CreateCardRequestDto {

    @NotBlank(message = "cardNumber cannot be empty")
    @Length(min = 16, max = 16, message = "cardNumber must be 16 digits")
    private String cardNumber;

    @NotBlank(message = "expirationDate cannot be empty")
    @Future(message = "invalid expirationDate")
    private LocalDate expirationDate;

    @NotBlank(message = "ownerId cannot be empty")
    private Long ownerId;
}