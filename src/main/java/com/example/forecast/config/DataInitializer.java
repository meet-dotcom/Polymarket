package com.example.forecast.config;

import com.example.forecast.entity.User;
import com.example.forecast.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(User.builder()
                    .username("alice")
                    .balance(new BigDecimal("1000.00"))
                    .createdAt(LocalDateTime.now())
                    .build());

            userRepository.save(User.builder()
                    .username("bob")
                    .balance(new BigDecimal("500.00"))
                    .createdAt(LocalDateTime.now())
                    .build());
        }
    }
}

