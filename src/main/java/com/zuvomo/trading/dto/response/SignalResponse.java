package com.zuvomo.trading.dto.response;

import com.zuvomo.trading.enums.Direction;
import com.zuvomo.trading.enums.SignalStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class SignalResponse {
    private Long id;
    private String symbol;
    private Direction direction;
    private BigDecimal entryPrice;
    private BigDecimal stopLoss;
    private BigDecimal targetPrice;
    private LocalDateTime entryTime;
    private LocalDateTime expiryTime;
    private LocalDateTime createdAt;
    private SignalStatus status;
    private BigDecimal realizedRoi;      // null until final state
    private BigDecimal currentPrice;     // live Binance price (only on GET by ID)
}
