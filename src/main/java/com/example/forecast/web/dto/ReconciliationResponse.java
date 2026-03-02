package com.example.forecast.web.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ReconciliationResponse {

    private Long userId;
    private BigDecimal userBalance;
    private BigDecimal ledgerBalance;
    private List<BetStatsDto> betStats;
    private List<String> anomalies;
}

