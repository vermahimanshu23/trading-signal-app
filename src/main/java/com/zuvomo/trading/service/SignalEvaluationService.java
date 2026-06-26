package com.zuvomo.trading.service;

import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.enums.Direction;
import com.zuvomo.trading.enums.SignalStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Pure business logic service for signal evaluation and ROI calculation.
 * No external dependencies — fully unit-testable without mocks.
 */
@Slf4j
@Service
public class SignalEvaluationService {

    private static final int ROI_SCALE = 2;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /**
     * Evaluates the status of a signal given the current market price.
     * Respects finality — once TARGET_HIT, STOPLOSS_HIT, or EXPIRED, returns as-is.
     *
     * @param signal       the signal to evaluate
     * @param currentPrice live market price
     * @return the new (or unchanged) status
     */
    public SignalStatus evaluate(Signal signal, BigDecimal currentPrice) {
        // Rule: Final states never transition
        if (signal.getStatus().isFinal()) {
            log.debug("Signal {} is already final ({}), skipping evaluation",
                    signal.getId(), signal.getStatus());
            return signal.getStatus();
        }

        // Rule: Check expiry first (only if no target/stop hit)
        if (LocalDateTime.now().isAfter(signal.getExpiryTime())) {
            log.debug("Signal {} expired at {}", signal.getId(), signal.getExpiryTime());
            return SignalStatus.EXPIRED;
        }

        // Evaluate based on direction
        if (signal.getDirection() == Direction.BUY) {
            return evaluateBuy(signal, currentPrice);
        } else {
            return evaluateSell(signal, currentPrice);
        }
    }

    private SignalStatus evaluateBuy(Signal signal, BigDecimal price) {
        // BUY: price >= targetPrice → TARGET_HIT
        if (price.compareTo(signal.getTargetPrice()) >= 0) {
            log.debug("Signal {} BUY TARGET_HIT: price={} >= target={}",
                    signal.getId(), price, signal.getTargetPrice());
            return SignalStatus.TARGET_HIT;
        }
        // BUY: price <= stopLoss → STOPLOSS_HIT
        if (price.compareTo(signal.getStopLoss()) <= 0) {
            log.debug("Signal {} BUY STOPLOSS_HIT: price={} <= stopLoss={}",
                    signal.getId(), price, signal.getStopLoss());
            return SignalStatus.STOPLOSS_HIT;
        }
        return SignalStatus.OPEN;
    }

    private SignalStatus evaluateSell(Signal signal, BigDecimal price) {
        // SELL: price <= targetPrice → TARGET_HIT
        if (price.compareTo(signal.getTargetPrice()) <= 0) {
            log.debug("Signal {} SELL TARGET_HIT: price={} <= target={}",
                    signal.getId(), price, signal.getTargetPrice());
            return SignalStatus.TARGET_HIT;
        }
        // SELL: price >= stopLoss → STOPLOSS_HIT
        if (price.compareTo(signal.getStopLoss()) >= 0) {
            log.debug("Signal {} SELL STOPLOSS_HIT: price={} >= stopLoss={}",
                    signal.getId(), price, signal.getStopLoss());
            return SignalStatus.STOPLOSS_HIT;
        }
        return SignalStatus.OPEN;
    }

    /**
     * Calculates ROI based on current price and direction.
     *
     * BUY ROI  = (currentPrice - entryPrice) / entryPrice * 100
     * SELL ROI = (entryPrice - currentPrice) / entryPrice * 100
     *
     * @param signal       signal to compute ROI for
     * @param currentPrice live or exit price
     * @return ROI rounded to 2 decimal places
     */
    public BigDecimal calculateRoi(Signal signal, BigDecimal currentPrice) {
        BigDecimal entryPrice = signal.getEntryPrice();

        BigDecimal roi;
        if (signal.getDirection() == Direction.BUY) {
            roi = currentPrice.subtract(entryPrice)
                    .divide(entryPrice, 10, RoundingMode.HALF_UP)
                    .multiply(HUNDRED);
        } else {
            roi = entryPrice.subtract(currentPrice)
                    .divide(entryPrice, 10, RoundingMode.HALF_UP)
                    .multiply(HUNDRED);
        }

        return roi.setScale(ROI_SCALE, RoundingMode.HALF_UP);
    }
}
