package com.example.forecast.web.dto;

import com.example.forecast.enums.BetStatus;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class BetStatsDto {
    private BetStatus status;
    private long count;
    private BigDecimal totalAmount;
}

