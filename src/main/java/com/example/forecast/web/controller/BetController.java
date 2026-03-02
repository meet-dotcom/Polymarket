package com.example.forecast.web.controller;

import com.example.forecast.entity.Bet;
import com.example.forecast.entity.IdempotencyKey;
import com.example.forecast.exception.ResourceNotFoundException;
import com.example.forecast.repository.BetRepository;
import com.example.forecast.repository.IdempotencyKeyRepository;
import com.example.forecast.service.BetService;
import com.example.forecast.web.dto.BetRequest;
import com.example.forecast.web.dto.SettleRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bets")
@RequiredArgsConstructor
public class BetController {

    private final BetService betService;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final BetRepository betRepository;

    @PostMapping
    public ResponseEntity<Bet> placeBet(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody BetRequest request) {

        var existingOpt = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            IdempotencyKey existing = existingOpt.get();
            if (!"bet".equals(existing.getApiType())
                    || !existing.getUserId().equals(request.getUserId())
                    || existing.getAmount().compareTo(request.getAmount()) != 0
                    || (existing.getGameId() != null
                    && !existing.getGameId().equals(request.getGameId()))) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            Bet bet = betRepository.findById(existing.getReferenceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bet not found"));
            return ResponseEntity.ok(bet);
        }

        Bet bet = betService.placeBet(
                request.getUserId(),
                request.getGameId(),
                request.getAmount(),
                idempotencyKey);
        return ResponseEntity.ok(bet);
    }

    @PostMapping("/{id}/settle")
    public ResponseEntity<Bet> settleBet(
            @PathVariable Long id,
            @Valid @RequestBody SettleRequest request) {
        Bet bet = betService.settleBet(id, request.getResult());
        return ResponseEntity.ok(bet);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Bet> cancelBet(@PathVariable Long id) {
        Bet bet = betService.cancelBet(id);
        return ResponseEntity.ok(bet);
    }
}

