package com.example.forecast;

import com.example.forecast.entity.Bet;
import com.example.forecast.enums.BetResult;
import com.example.forecast.enums.BetStatus;
import com.example.forecast.exception.InsufficientBalanceException;
import com.example.forecast.exception.InvalidStateException;
import com.example.forecast.repository.BetRepository;
import com.example.forecast.repository.UserRepository;
import com.example.forecast.service.BetService;
import com.example.forecast.service.ReconciliationService;
import com.example.forecast.service.UserService;
import com.example.forecast.web.dto.ReconciliationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CoreUseCasesTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private BetService betService;

    @Autowired
    private BetRepository betRepository;

    @Autowired
    private ReconciliationService reconciliationService;

    private Long aliceId;

    @BeforeEach
    void setup() {
        aliceId = userRepository.findAll().stream()
                .filter(u -> "alice".equals(u.getUsername()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    @Test
    void deposit_shouldIncreaseBalance_twiceWithDifferentKeys() {
        BigDecimal before = userRepository.findById(aliceId).orElseThrow().getBalance();

        userService.deposit(aliceId, new BigDecimal("100"), "key-1");
        BigDecimal afterFirst = userRepository.findById(aliceId).orElseThrow().getBalance();
        assertThat(afterFirst).isEqualByComparingTo(before.add(new BigDecimal("100")));

        userService.deposit(aliceId, new BigDecimal("100"), "key-2");
        BigDecimal afterSecond = userRepository.findById(aliceId).orElseThrow().getBalance();
        assertThat(afterSecond).isEqualByComparingTo(before.add(new BigDecimal("200")));
    }

    @Test
    void placeBet_shouldFailWhenInsufficientBalance() {
        BigDecimal bigAmount = new BigDecimal("1000000");
        assertThatThrownBy(() -> betService.placeBet(aliceId, "GAME-1", bigAmount, "bet-key-1"))
                .isInstanceOf(InsufficientBalanceException.class);
    }

    @Test
    void placeBet_andWinSettlement_shouldUpdateBalanceAndStatus() {
        BigDecimal before = userRepository.findById(aliceId).orElseThrow().getBalance();

        Bet bet = betService.placeBet(aliceId, "GAME-1", new BigDecimal("100"), "bet-key-2");
        assertThat(bet.getStatus()).isEqualTo(BetStatus.PLACED);

        betService.settleBet(bet.getId(), BetResult.WIN);

        Bet settled = betRepository.findById(bet.getId()).orElseThrow();
        assertThat(settled.getStatus()).isEqualTo(BetStatus.SETTLED);
        assertThat(settled.getResult()).isEqualTo(BetResult.WIN);

        BigDecimal after = userRepository.findById(aliceId).orElseThrow().getBalance();
        assertThat(after).isEqualByComparingTo(before.add(new BigDecimal("100")));
    }

    @Test
    void settleTwice_shouldFail() {
        Bet bet = betService.placeBet(aliceId, "GAME-2", new BigDecimal("50"), "bet-key-3");
        betService.settleBet(bet.getId(), BetResult.LOSE);

        assertThatThrownBy(() -> betService.settleBet(bet.getId(), BetResult.WIN))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void cancelBet_shouldRefund() {
        BigDecimal before = userRepository.findById(aliceId).orElseThrow().getBalance();

        Bet bet = betService.placeBet(aliceId, "GAME-3", new BigDecimal("80"), "bet-key-4");
        BigDecimal afterPlace = userRepository.findById(aliceId).orElseThrow().getBalance();
        assertThat(afterPlace).isEqualByComparingTo(before.subtract(new BigDecimal("80")));

        betService.cancelBet(bet.getId());

        Bet cancelled = betRepository.findById(bet.getId()).orElseThrow();
        assertThat(cancelled.getStatus()).isEqualTo(BetStatus.CANCELLED);

        BigDecimal afterCancel = userRepository.findById(aliceId).orElseThrow().getBalance();
        assertThat(afterCancel).isEqualByComparingTo(before);
    }

    @Test
    void reconcile_shouldReturnResponse() {
        userService.deposit(aliceId, new BigDecimal("50"), "key-10");
        Bet bet = betService.placeBet(aliceId, "GAME-4", new BigDecimal("20"), "bet-key-10");
        betService.settleBet(bet.getId(), BetResult.LOSE);

        ReconciliationResponse resp = reconciliationService.reconcile(aliceId);
        assertThat(resp.getUserId()).isEqualTo(aliceId);
        assertThat(resp.getUserBalance()).isNotNull();
        assertThat(resp.getLedgerBalance()).isNotNull();
    }
}

