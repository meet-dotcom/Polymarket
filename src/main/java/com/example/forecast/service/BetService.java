package com.example.forecast.service;

import com.example.forecast.entity.*;
import com.example.forecast.enums.*;
import com.example.forecast.exception.*;
import com.example.forecast.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BetService {

    private final UserRepository userRepository;
    private final BetRepository betRepository;
    private final LedgerRepository ledgerRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Transactional
    public Bet placeBet(Long userId, String gameId, BigDecimal amount, String idempotencyKey) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        user.setBalance(user.getBalance().subtract(amount));
        userRepository.save(user);

        Bet bet = Bet.builder()
                .userId(userId)
                .gameId(gameId)
                .amount(amount)
                .status(BetStatus.PLACED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        betRepository.save(bet);

        Ledger ledger = Ledger.builder()
                .userId(userId)
                .amount(amount.negate())
                .type(LedgerType.BET_PLACE)
                .referenceId(bet.getId())
                .createdAt(LocalDateTime.now())
                .build();
        ledgerRepository.save(ledger);

        IdempotencyKey ik = IdempotencyKey.builder()
                .idempotencyKey(idempotencyKey)
                .apiType("bet")
                .userId(userId)
                .amount(amount)
                .gameId(gameId)
                .referenceId(bet.getId())
                .createdAt(LocalDateTime.now())
                .build();
        idempotencyKeyRepository.save(ik);

        return bet;
    }

    @Transactional
    public Bet settleBet(Long betId, BetResult result) {
        Bet bet = betRepository.findByIdForUpdate(betId)
                .orElseThrow(() -> new ResourceNotFoundException("Bet not found"));

        if (bet.getStatus() != BetStatus.PLACED) {
            throw new InvalidStateException("Bet is not in PLACED state");
        }

        bet.setStatus(BetStatus.SETTLED);
        bet.setResult(result);
        bet.setUpdatedAt(LocalDateTime.now());

        if (result == BetResult.WIN) {
            BigDecimal winAmount = bet.getAmount().multiply(BigDecimal.valueOf(2));

            User user = userRepository.findByIdForUpdate(bet.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            user.setBalance(user.getBalance().add(winAmount));
            userRepository.save(user);

            Ledger ledger = Ledger.builder()
                    .userId(bet.getUserId())
                    .amount(winAmount)
                    .type(LedgerType.BET_WIN)
                    .referenceId(bet.getId())
                    .createdAt(LocalDateTime.now())
                    .build();
            ledgerRepository.save(ledger);
        }

        return betRepository.save(bet);
    }

    @Transactional
    public Bet cancelBet(Long betId) {
        Bet bet = betRepository.findByIdForUpdate(betId)
                .orElseThrow(() -> new ResourceNotFoundException("Bet not found"));

        if (bet.getStatus() != BetStatus.PLACED) {
            throw new InvalidStateException("Bet is not in PLACED state");
        }

        User user = userRepository.findByIdForUpdate(bet.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setBalance(user.getBalance().add(bet.getAmount()));
        userRepository.save(user);

        Ledger ledger = Ledger.builder()
                .userId(bet.getUserId())
                .amount(bet.getAmount())
                .type(LedgerType.BET_CANCEL_REFUND)
                .referenceId(bet.getId())
                .createdAt(LocalDateTime.now())
                .build();
        ledgerRepository.save(ledger);

        bet.setStatus(BetStatus.CANCELLED);
        bet.setUpdatedAt(LocalDateTime.now());

        return betRepository.save(bet);
    }
}

