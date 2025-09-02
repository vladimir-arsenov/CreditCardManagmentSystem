package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardResponseDto;
import com.example.bankcards.dto.card.CreateCardRequestDto;
import com.example.bankcards.dto.transaction.TransactionRequestDto;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
@Validated
@Tag(name = "Cards", description = "Управление банковскими картами")
public class CardController {

    private final CardService cardService;

    @Operation(summary = "Создать карту", description = "Доступно только ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Карта успешно создана",
                    content = @Content(schema = @Schema(implementation = CardResponseDto.class))),
            @ApiResponse(responseCode = "403", description = "Нет доступа"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public CardResponseDto create(@Valid @RequestBody CreateCardRequestDto req) {
        return cardService.createCard(req);
    }

    @Operation(summary = "Получить карту", description = "ADMIN может получить любую карту, USER — только свою")
    @ApiResponse(responseCode = "200", description = "Карта найдена")
    @GetMapping("/{id}")
    public CardResponseDto get(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return cardService.getCard(id, user);
    }

    @Operation(summary = "Список всех карт", description = "Доступно только ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<CardResponseDto> getAll() {
        return cardService.getAllCards();
    }

    @Operation(summary = "Удалить карту", description = "Доступно только ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Заблокировать карту", description = "Доступно только ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/block")
    public CardResponseDto block(@PathVariable Long id) {
        return cardService.blockCard(id);
    }

    @Operation(summary = "Активировать карту", description = "Доступно только ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/activate")
    public CardResponseDto activate(@PathVariable Long id) {
        return cardService.activateCard(id);
    }

    @Operation(summary = "Мои карты", description = "USER получает список своих карт с пагинацией")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/my")
    public Page<CardResponseDto> myCards(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return cardService.getMyCards(user, page, size);
    }

    @Operation(summary = "Баланс карты", description = "USER получает баланс своей карты")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{id}/balance")
    public BigDecimal balance(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return cardService.getBalance(id, user);
    }

    @Operation(summary = "Запросить блокировку карты", description = "USER может отправить запрос на блокировку своей карты")
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/{id}/requestBlock")
    public void requestBlock(@AuthenticationPrincipal User user, @PathVariable Long id) {
        cardService.requestBlock(id, user);
    }

    @Operation(summary = "Перевод между своими картами", description = "USER может перевести деньги между своими картами")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/transfer")
    public void transfer(@Valid @RequestBody TransactionRequestDto req, @AuthenticationPrincipal User user) {
        cardService.transfer(req, user);
    }
}