package com.example.forecast.web.controller;

import com.example.forecast.service.ReconciliationService;
import com.example.forecast.web.dto.ReconciliationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final ReconciliationService reconciliationService;

    @GetMapping("/reconcile")
    public ReconciliationResponse reconcile(@RequestParam Long userId) {
        return reconciliationService.reconcile(userId);
    }
}

