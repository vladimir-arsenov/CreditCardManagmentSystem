package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardResponseDto;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.UserRole;
import com.example.bankcards.security.JwtService;
import com.example.bankcards.service.CardService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CardController.class)
@AutoConfigureMockMvc
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;
    @MockitoBean
    private JwtService jwtService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .name("TestUser")
                .phone("12345")
                .role(UserRole.USER)
                .build();
    }

    @Test
    void create_shouldReturnCreatedCard() throws Exception {
        var dto = new CardResponseDto(10L, "**** **** **** 1234", "TestUser",
                LocalDate.now().plusYears(1), "ACTIVE", BigDecimal.ZERO);

        when(cardService.createCard(any())).thenReturn(dto);

        mockMvc.perform(post("/api/v1/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cardNumber": "1234567812341234",
                                  "expirationDate": "2030-12-31",
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.maskedCardNumber").value("**** **** **** 1234"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void create_EntityNotFoundException_shouldReturnNotFound() throws Exception {
        when(cardService.createCard(any())).thenThrow(new EntityNotFoundException("User not found"));

        var result = mockMvc.perform(post("/api/v1/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cardNumber": "1234567812341234",
                                  "expirationDate": "2030-12-31",
                                  "ownerId": 2
                                }
                                """))
                .andExpect(status().isNotFound())
                .andReturn();

        assertEquals("User not found", result.getResponse().getContentAsString());
    }

    @Test
    void get_validId_shouldReturnCard() throws Exception {
        var dto = new CardResponseDto(1L, "**** **** **** 4321", "TestUser",
                LocalDate.now().plusYears(1), "ACTIVE", BigDecimal.TEN);

        when(cardService.getCard(eq(1L), any(User.class))).thenReturn(dto);

        mockMvc.perform(get("/api/v1/cards/1")
                        .principal(() -> testUser.getUsername()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.ownerName").value("TestUser"));
    }

    @Test
    void get_AccessDeniedExceptionThrown_shouldReturnForbidden() throws Exception {
        when(cardService.getCard(eq(1L), any(User.class))).thenThrow(new AccessDeniedException("Access denied"));

        mockMvc.perform(get("/api/v1/cards/1")
                        .principal(() -> testUser.getUsername()))
                .andExpect(status().isForbidden());
    }

    @Test
    void delete_existing_shouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/cards/5"))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCard(5L);
    }

    @Test
    void balance_valid_shouldReturnBalance() throws Exception {
        when(cardService.getBalance(eq(1L), any(User.class)))
                .thenReturn(new BigDecimal("100.0"));

        var result = mockMvc.perform(get("/api/v1/cards/1/balance")
                        .principal(() -> testUser.getUsername()))
                .andExpect(status().isOk())
                .andExpect(content().string(contains("100.0"))).andReturn();

        assertEquals("100.0", result.getResponse().getContentAsString());
    }

    @Test
    void transfer_valid_shouldReturnOk() throws Exception {
        mockMvc.perform(post("/api/v1/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "idFrom": 1,
                              "idTo": 2,
                              "amount": 50
                            }
                            """))
                .andExpect(status().isOk());

        verify(cardService).transfer(
                argThat(req -> req.getIdFrom() == 1 && req.getIdTo() == 2 && req.getAmount().intValue() == 50),
                any(User.class)
        );
    }
}
