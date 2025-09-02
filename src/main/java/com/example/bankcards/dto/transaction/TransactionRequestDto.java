package com.example.bankcards.dto.transaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class TransactionRequestDto {

    @NotBlank(message = "idTo cannot be empty")
    private Long idTo;

    @NotBlank(message = "idFrom cannot be empty")
    private Long idFrom;

    @NotBlank(message = "amount cannot be empty")
    @Positive(message = "amount must be more than zero")
    private BigDecimal amount;
}
