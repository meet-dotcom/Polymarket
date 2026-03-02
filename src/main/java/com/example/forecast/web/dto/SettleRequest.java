package com.example.forecast.web.dto;

import com.example.forecast.enums.BetResult;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SettleRequest {

    @NotNull
    private BetResult result;
}

