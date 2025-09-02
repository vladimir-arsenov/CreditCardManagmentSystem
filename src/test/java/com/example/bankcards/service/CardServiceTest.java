package com.example.bankcards.service;

import com.example.bankcards.dto.card.CreateCardRequestDto;
import com.example.bankcards.dto.transaction.TransactionRequestDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.UserRole;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @InjectMocks
    private CardService cardService;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).name("User").phone("123").role(UserRole.USER).build();
    }

    @Test
    void createCard_validUser_shouldSaveCard() {
        var req = new CreateCardRequestDto("1234567890123456", LocalDate.now().plusYears(1), 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> {
            Card c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        var result = cardService.createCard(req);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getMaskedNumber()).endsWith("3456");
    }

    @Test
    void createCard_userNotFound_shouldThrowEntityNotFoundException() {
        var req = new CreateCardRequestDto("1111222233334444", LocalDate.now().plusYears(1), 99L);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.createCard(req))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void blockCard_shouldChangeStatus() {
        var card = Card.builder().id(1L).owner(User.builder().name("").build()).cardNumber("1111222233334444").status(CardStatus.ACTIVE).build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenReturn(card);

        var result = cardService.blockCard(1L);

        assertThat(result.getStatus()).isEqualTo("BLOCKED");
    }

    @Test
    void transfer_valid_shouldTransferMoney() {
        var from = Card.builder().id(1L).owner(owner).status(CardStatus.ACTIVE).balance(BigDecimal.valueOf(100)).build();
        var to = Card.builder().id(2L).owner(owner).status(CardStatus.ACTIVE).balance(BigDecimal.ZERO).build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(from));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(to));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction t = inv.getArgument(0);
            t.setId(5L);
            return t;
        });
        var request = new TransactionRequestDto(2L, 1L, BigDecimal.valueOf(50));
        cardService.transfer(request, owner);

        assertThat(from.getBalance()).isEqualByComparingTo("50");
        assertThat(to.getBalance()).isEqualByComparingTo("50");
        verify(transactionRepository).save(argThat(t ->
                t.getFromCard().equals(from)
                        && t.getToCard().equals(to)
                        && t.getAmount().compareTo(BigDecimal.valueOf(50)) == 0
        ));
    }

    @Test
    void transfer_insufficientBalance_shouldThrow() {
        var from = Card.builder().id(1L).owner(owner).status(CardStatus.ACTIVE).balance(BigDecimal.valueOf(10)).build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(from));

        var request = new TransactionRequestDto(2L, 1L, BigDecimal.valueOf(50));

        assertThatThrownBy(() -> cardService.transfer(request, owner))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough money");
    }

    @Test
    void getBalance_ownerMismatch_shouldThrowAccessDenied() {
        var anotherUser = User.builder().id(2L).build();
        var card = Card.builder().id(1L).owner(owner).balance(BigDecimal.TEN).build();

        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));


        assertThrows(AccessDeniedException.class, () -> cardService.getBalance(1L, anotherUser));
    }
}
