package com.example.forecast.service;

import com.example.forecast.entity.Bet;
import com.example.forecast.entity.Ledger;
import com.example.forecast.entity.User;
import com.example.forecast.enums.*;
import com.example.forecast.exception.ResourceNotFoundException;
import com.example.forecast.repository.*;
import com.example.forecast.web.dto.BetStatsDto;
import com.example.forecast.web.dto.ReconciliationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final UserRepository userRepository;
    private final BetRepository betRepository;
    private final LedgerRepository ledgerRepository;

    @Transactional(readOnly = true)
    public ReconciliationResponse reconcile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Ledger> ledgers = ledgerRepository.findByUserId(userId);
        BigDecimal ledgerBalance = ledgers.stream()
                .map(Ledger::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Bet> bets = betRepository.findByUserId(userId);

        Map<BetStatus, List<Bet>> byStatus = bets.stream()
                .collect(Collectors.groupingBy(Bet::getStatus));

        List<BetStatsDto> stats = Arrays.stream(BetStatus.values())
                .map(status -> {
                    List<Bet> list = byStatus.getOrDefault(status, List.of());
                    long count = list.size();
                    BigDecimal total = list.stream()
                            .map(Bet::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new BetStatsDto(status, count, total);
                }).toList();

        List<String> anomalies = new ArrayList<>();

        Map<Long, List<Ledger>> ledgerByRef = ledgers.stream()
                .collect(Collectors.groupingBy(l ->
                        Optional.ofNullable(l.getReferenceId()).orElse(-1L)));

        for (Bet bet : bets) {
            List<Ledger> refLedgers = ledgerByRef.getOrDefault(bet.getId(), List.of());
            boolean hasPlace = refLedgers.stream()
                    .anyMatch(l -> l.getType() == LedgerType.BET_PLACE);
            if (!hasPlace) {
                anomalies.add("Bet " + bet.getId() + " missing BET_PLACE ledger");
            }

            if (bet.getStatus() == BetStatus.SETTLED && bet.getResult() == BetResult.WIN) {
                long winCount = refLedgers.stream()
                        .filter(l -> l.getType() == LedgerType.BET_WIN)
                        .count();
                if (winCount == 0) {
                    anomalies.add("Bet " + bet.getId() + " WIN but no BET_WIN ledger");
                } else if (winCount > 1) {
                    anomalies.add("Bet " + bet.getId() + " has multiple BET_WIN ledgers");
                }
            }

            if (bet.getStatus() == BetStatus.CANCELLED) {
                boolean hasRefund = refLedgers.stream()
                        .anyMatch(l -> l.getType() == LedgerType.BET_CANCEL_REFUND);
                if (!hasRefund) {
                    anomalies.add("Bet " + bet.getId() + " CANCELLED but no refund ledger");
                }
            }
        }

        Set<Long> betIds = bets.stream().map(Bet::getId).collect(Collectors.toSet());
        for (Ledger ledger : ledgers) {
            Long refId = ledger.getReferenceId();
            if (refId != null && !betIds.contains(refId)) {
                anomalies.add("Ledger " + ledger.getId() + " references missing Bet " + refId);
            }
        }

        if (user.getBalance().compareTo(ledgerBalance) != 0) {
            anomalies.add("User balance(" + user.getBalance()
                    + ") != ledger balance(" + ledgerBalance + ")");
        }

        return ReconciliationResponse.builder()
                .userId(userId)
                .userBalance(user.getBalance())
                .ledgerBalance(ledgerBalance)
                .betStats(stats)
                .anomalies(anomalies)
                .build();
    }
}

