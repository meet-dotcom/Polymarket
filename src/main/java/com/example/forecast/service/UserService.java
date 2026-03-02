package com.example.forecast.service;

import com.example.forecast.entity.IdempotencyKey;
import com.example.forecast.entity.Ledger;
import com.example.forecast.entity.User;
import com.example.forecast.enums.LedgerType;
import com.example.forecast.exception.ResourceNotFoundException;
import com.example.forecast.repository.IdempotencyKeyRepository;
import com.example.forecast.repository.LedgerRepository;
import com.example.forecast.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final LedgerRepository ledgerRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Transactional
    public User deposit(Long userId, BigDecimal amount, String idempotencyKey) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setBalance(user.getBalance().add(amount));
        userRepository.save(user);

        Ledger ledger = Ledger.builder()
                .userId(userId)
                .amount(amount)
                .type(LedgerType.DEPOSIT)
                .createdAt(LocalDateTime.now())
                .build();
        ledgerRepository.save(ledger);

        IdempotencyKey ik = IdempotencyKey.builder()
                .idempotencyKey(idempotencyKey)
                .apiType("deposit")
                .userId(userId)
                .amount(amount)
                .createdAt(LocalDateTime.now())
                .build();
        idempotencyKeyRepository.save(ik);

        return user;
    }
}

