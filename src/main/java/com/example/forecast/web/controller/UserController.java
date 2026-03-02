package com.example.forecast.web.controller;

import com.example.forecast.entity.IdempotencyKey;
import com.example.forecast.entity.User;
import com.example.forecast.exception.ResourceNotFoundException;
import com.example.forecast.repository.IdempotencyKeyRepository;
import com.example.forecast.repository.UserRepository;
import com.example.forecast.service.UserService;
import com.example.forecast.web.dto.DepositRequest;
import com.example.forecast.web.dto.DepositResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final UserRepository userRepository;

    @PostMapping("/{id}/deposit")
    public ResponseEntity<DepositResponse> deposit(
            @PathVariable Long id,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody DepositRequest request) {

        var existingOpt = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            IdempotencyKey existing = existingOpt.get();
            if (!"deposit".equals(existing.getApiType())
                    || !existing.getUserId().equals(id)
                    || existing.getAmount().compareTo(request.getAmount()) != 0) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            return ResponseEntity.ok(new DepositResponse(user.getBalance()));
        }

        User user = userService.deposit(id, request.getAmount(), idempotencyKey);
        return ResponseEntity.ok(new DepositResponse(user.getBalance()));
    }
}

