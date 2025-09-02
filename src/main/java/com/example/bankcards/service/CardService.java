package com.example.bankcards.service;

import com.example.bankcards.dto.card.CardResponseDto;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public CardResponseDto createCard(CreateCardRequestDto req) {
        log.info("Creating new card for ownerId={}", req.getOwnerId());

        var owner = userRepository.findById(req.getOwnerId())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        var card = Card.builder()
                .cardNumber(req.getCardNumber())
                .expirationDate(req.getExpirationDate())
                .status(CardStatus.ACTIVE)
                .owner(owner)
                .balance(BigDecimal.ZERO)
                .build();
        var saved = cardRepository.save(card);
        log.info("Card created with id={} for ownerId={}", saved.getId(), owner.getId());

        return toDto(saved);
    }

    public CardResponseDto blockCard(Long id) {
        log.info("Blocking card with id={}", id);

        var card = getOrThrow(id);
        card.setStatus(CardStatus.BLOCKED);

        return toDto(cardRepository.save(card));
    }

    public CardResponseDto activateCard(Long id) {
        log.info("Activating card with id={}", id);

        var card = getOrThrow(id);
        card.setStatus(CardStatus.ACTIVE);

        return toDto(cardRepository.save(card));
    }

    public void deleteCard(Long id) {
        log.info("Deleting card with id={}", id);

        if (!cardRepository.existsById(id)) {
            throw new EntityNotFoundException("Card not found");
        }
        cardRepository.deleteById(id);

        log.info("Card with id={} deleted", id);
    }

    public List<CardResponseDto> getAllCards() {
        return cardRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public CardResponseDto getCard(Long id, User user) {
        log.info("Fetching card {} by user {}", id, user.getId());

        var card = getOrThrow(id);

        if (user.getRole() != UserRole.ADMIN && !card.getOwner().getId().equals(user.getId())) {
            log.warn("Access denied: user {} tried to access card {}", user.getId(), id);
            throw new AccessDeniedException("Access denied");
        }

        return toDto(card);
    }

    @Scheduled(cron = "@monthly")
    public void expireCards() {
        log.info("Checking for expired cards...");

        var cards = cardRepository.findByExpirationDateIsBefore(LocalDate.now().plusDays(1));

        cardRepository.saveAll(cards.stream().peek(c -> {
            log.info("Card expired: id={}", c.getId());
            c.setStatus(CardStatus.EXPIRED);
        }).toList());
    }

    public Page<CardResponseDto> getMyCards(User user, int page, int size) {
        log.debug("Fetching cards for userId={} with page={} size={}", user.getId(), page, size);

        return cardRepository.findByOwner(user, PageRequest.of(page, size))
                .map(this::toDto);
    }

    public void requestBlock(Long id, @AuthenticationPrincipal User user) {
        log.info("User {} is requesting block for card {}", user.getId(), id);

        var card = getOrThrow(id);

        if (!card.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Access denied");
        }

        card.setStatus(CardStatus.BLOCK_REQUEST);
        cardRepository.save(card);

        log.info("Card {} set to BLOCK_REQUEST", id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void transfer(TransactionRequestDto request, @AuthenticationPrincipal User user) {
        log.info("User {} initiating transfer: fromCard={} toCard={} amount={}",
                user.getId(), request.getIdFrom(), request.getIdTo(), request.getAmount());

        var amount = request.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("Invalid transfer amount={} by user={}", amount, user.getId());
            throw new IllegalStateException("Amount must be positive");
        }

        var from = getOrThrow(request.getIdFrom());

        if (!from.getOwner().getId().equals(user.getId())) {
            log.warn("Access denied: user {} tried to transfer from card {}", user.getId(), from.getId());
            throw new AccessDeniedException("Access denied");
        }
        if (from.getBalance().compareTo(amount) < 0) {
            log.warn("Insufficient balance on card {} by user {}", from.getId(), user.getId());
            throw new IllegalStateException("Not enough money");
        }

        var to = getOrThrow(request.getIdTo());

        if (from.getStatus() != CardStatus.ACTIVE) {
            log.warn("Transfer failed: inactive card involved (fromId={})", from.getId());
            throw new IllegalStateException("Sender's card is no longer active");
        }
        if (to.getStatus() != CardStatus.ACTIVE) {
            log.warn("Transfer failed: inactive card involved (toId={})", to.getId());
            throw new IllegalStateException("Receiver's card is no longer active");
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        cardRepository.save(from);
        cardRepository.save(to);

        var transaction = Transaction.builder()
                .fromCard(from)
                .toCard(to)
                .amount(amount)
                .timestamp(LocalDateTime.now())
                .description("User transfer")
                .build();
        var saved = transactionRepository.save(transaction);

        log.info("Transfer completed. Transaction id={} amount={} from={} to={}",
                saved.getId(), amount, from.getId(), to.getId());
    }

    public BigDecimal getBalance(Long id, User user) {
        log.info("Fetching balance for card={} by user={}", id, user.getId());

        var card = getOrThrow(id);

        if (!card.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Access denied");
        }

        return card.getBalance();
    }

    private CardResponseDto toDto(Card c) {
        return new CardResponseDto(
                c.getId(),
                maskCardNumber(c.getCardNumber()),
                c.getOwner().getName(),
                c.getExpirationDate(),
                c.getStatus().name(),
                c.getBalance()
        );
    }

    private String maskCardNumber(String number) {
        return "**** **** **** " + number.substring(number.length() - 4);
    }

    private Card getOrThrow(Long id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Card not found"));
    }
}