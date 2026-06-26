package com.zuvomo.trading.service;

import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.enums.Direction;
import com.zuvomo.trading.enums.SignalStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SignalEvaluationServiceTest {

    private SignalEvaluationService evaluationService;

    @BeforeEach
    void setUp() {
        evaluationService = new SignalEvaluationService();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Signal buildBuySignal(BigDecimal entry, BigDecimal stopLoss, BigDecimal target) {
        return Signal.builder()
                .id(1L)
                .direction(Direction.BUY)
                .entryPrice(entry)
                .stopLoss(stopLoss)
                .targetPrice(target)
                .status(SignalStatus.OPEN)
                .entryTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().plusDays(1))
                .build();
    }

    private Signal buildSellSignal(BigDecimal entry, BigDecimal stopLoss, BigDecimal target) {
        return Signal.builder()
                .id(2L)
                .direction(Direction.SELL)
                .entryPrice(entry)
                .stopLoss(stopLoss)
                .targetPrice(target)
                .status(SignalStatus.OPEN)
                .entryTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().plusDays(1))
                .build();
    }

    // ─── BUY Signal Evaluation ────────────────────────────────────────────────

    @Nested
    @DisplayName("BUY Signal Status Evaluation")
    class BuyEvaluationTests {

        @Test
        @DisplayName("BUY: price >= target → TARGET_HIT")
        void buyTargetHit_whenPriceEqualsTarget() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("120"));
            assertThat(result).isEqualTo(SignalStatus.TARGET_HIT);
        }

        @Test
        @DisplayName("BUY: price above target → TARGET_HIT")
        void buyTargetHit_whenPriceAboveTarget() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("135"));
            assertThat(result).isEqualTo(SignalStatus.TARGET_HIT);
        }

        @Test
        @DisplayName("BUY: price <= stopLoss → STOPLOSS_HIT")
        void buyStopLossHit_whenPriceEqualsStopLoss() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("90"));
            assertThat(result).isEqualTo(SignalStatus.STOPLOSS_HIT);
        }

        @Test
        @DisplayName("BUY: price below stopLoss → STOPLOSS_HIT")
        void buyStopLossHit_whenPriceBelowStopLoss() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("85"));
            assertThat(result).isEqualTo(SignalStatus.STOPLOSS_HIT);
        }

        @Test
        @DisplayName("BUY: price between stopLoss and target → OPEN")
        void buyRemainsOpen_whenPriceBetween() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("105"));
            assertThat(result).isEqualTo(SignalStatus.OPEN);
        }
    }

    // ─── SELL Signal Evaluation ───────────────────────────────────────────────

    @Nested
    @DisplayName("SELL Signal Status Evaluation")
    class SellEvaluationTests {

        @Test
        @DisplayName("SELL: price <= target → TARGET_HIT")
        void sellTargetHit_whenPriceEqualsTarget() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("80"));
            assertThat(result).isEqualTo(SignalStatus.TARGET_HIT);
        }

        @Test
        @DisplayName("SELL: price below target → TARGET_HIT")
        void sellTargetHit_whenPriceBelowTarget() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("70"));
            assertThat(result).isEqualTo(SignalStatus.TARGET_HIT);
        }

        @Test
        @DisplayName("SELL: price >= stopLoss → STOPLOSS_HIT")
        void sellStopLossHit_whenPriceEqualsStopLoss() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("110"));
            assertThat(result).isEqualTo(SignalStatus.STOPLOSS_HIT);
        }

        @Test
        @DisplayName("SELL: price between target and stopLoss → OPEN")
        void sellRemainsOpen_whenPriceBetween() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("95"));
            assertThat(result).isEqualTo(SignalStatus.OPEN);
        }
    }

    // ─── Expiry Tests ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Expiry Logic")
    class ExpiryTests {

        @Test
        @DisplayName("OPEN signal past expiry → EXPIRED")
        void signalExpires_whenCurrentTimeAfterExpiry() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));
            signal.setExpiryTime(LocalDateTime.now().minusMinutes(1)); // already expired

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("105"));
            assertThat(result).isEqualTo(SignalStatus.EXPIRED);
        }

        @Test
        @DisplayName("Signal within expiry stays OPEN")
        void signalDoesNotExpire_whenWithinExpiry() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));
            // expiry in future (set by default in builder)

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("105"));
            assertThat(result).isEqualTo(SignalStatus.OPEN);
        }
    }

    // ─── Finality Tests ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Final State Immutability")
    class FinalityTests {

        @Test
        @DisplayName("TARGET_HIT signal never transitions")
        void targetHitSignal_remainsFinal() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));
            signal.setStatus(SignalStatus.TARGET_HIT);

            // Even if price drops below stop loss
            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("50"));
            assertThat(result).isEqualTo(SignalStatus.TARGET_HIT);
        }

        @Test
        @DisplayName("STOPLOSS_HIT signal never transitions")
        void stopLossHitSignal_remainsFinal() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));
            signal.setStatus(SignalStatus.STOPLOSS_HIT);

            // Even if price rockets above target
            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("999"));
            assertThat(result).isEqualTo(SignalStatus.STOPLOSS_HIT);
        }

        @Test
        @DisplayName("EXPIRED signal never transitions")
        void expiredSignal_remainsFinal() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));
            signal.setStatus(SignalStatus.EXPIRED);
            signal.setExpiryTime(LocalDateTime.now().minusDays(1));

            SignalStatus result = evaluationService.evaluate(signal, new BigDecimal("150"));
            assertThat(result).isEqualTo(SignalStatus.EXPIRED);
        }
    }

    // ─── ROI Tests ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("ROI Calculation")
    class RoiTests {

        @Test
        @DisplayName("BUY ROI: positive when price above entry")
        void buyRoi_positive() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            BigDecimal roi = evaluationService.calculateRoi(signal, new BigDecimal("120"));
            // (120 - 100) / 100 * 100 = 20.00
            assertThat(roi).isEqualByComparingTo(new BigDecimal("20.00"));
        }

        @Test
        @DisplayName("BUY ROI: negative when price below entry")
        void buyRoi_negative() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            BigDecimal roi = evaluationService.calculateRoi(signal, new BigDecimal("90"));
            // (90 - 100) / 100 * 100 = -10.00
            assertThat(roi).isEqualByComparingTo(new BigDecimal("-10.00"));
        }

        @Test
        @DisplayName("SELL ROI: positive when price below entry")
        void sellRoi_positive() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            BigDecimal roi = evaluationService.calculateRoi(signal, new BigDecimal("80"));
            // (100 - 80) / 100 * 100 = 20.00
            assertThat(roi).isEqualByComparingTo(new BigDecimal("20.00"));
        }

        @Test
        @DisplayName("SELL ROI: negative when price above entry")
        void sellRoi_negative() {
            Signal signal = buildSellSignal(
                    new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("80"));

            BigDecimal roi = evaluationService.calculateRoi(signal, new BigDecimal("110"));
            // (100 - 110) / 100 * 100 = -10.00
            assertThat(roi).isEqualByComparingTo(new BigDecimal("-10.00"));
        }

        @Test
        @DisplayName("ROI is exactly 2 decimal places")
        void roiPrecision_twoDecimals() {
            Signal signal = buildBuySignal(
                    new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("120"));

            BigDecimal roi = evaluationService.calculateRoi(signal, new BigDecimal("113.333333"));
            assertThat(roi.scale()).isEqualTo(2);
        }
    }
}
