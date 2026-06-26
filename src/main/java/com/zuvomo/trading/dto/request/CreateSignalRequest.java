package com.zuvomo.trading.dto.request;

import com.zuvomo.trading.enums.Direction;
import com.zuvomo.trading.validation.ValidSignalPrices;
import com.zuvomo.trading.validation.ValidSignalTime;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@ValidSignalPrices   // cross-field price validation (BUY/SELL rules)
@ValidSignalTime     // cross-field time validation
public class CreateSignalRequest {

    @NotBlank(message = "Symbol is required")
    @Pattern(regexp = "^[A-Z]{2,10}USDT$|^[A-Z]{2,10}BTC$|^[A-Z]{2,10}ETH$|^[A-Z]{2,10}BNB$",
             message = "Symbol must be a valid trading pair e.g. BTCUSDT")
    private String symbol;

    @NotNull(message = "Direction is required (BUY or SELL)")
    private Direction direction;

    @NotNull(message = "Entry price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Entry price must be positive")
    @Digits(integer = 20, fraction = 8, message = "Entry price format invalid")
    private BigDecimal entryPrice;

    @NotNull(message = "Stop loss is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Stop loss must be positive")
    @Digits(integer = 20, fraction = 8, message = "Stop loss format invalid")
    private BigDecimal stopLoss;

    @NotNull(message = "Target price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Target price must be positive")
    @Digits(integer = 20, fraction = 8, message = "Target price format invalid")
    private BigDecimal targetPrice;

    @NotNull(message = "Entry time is required")
    private LocalDateTime entryTime;

    @NotNull(message = "Expiry time is required")
    private LocalDateTime expiryTime;
}
