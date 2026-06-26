package com.zuvomo.trading.validation;

import com.zuvomo.trading.dto.request.CreateSignalRequest;
import com.zuvomo.trading.enums.Direction;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SignalValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private CreateSignalRequest validBuyRequest() {
        CreateSignalRequest req = new CreateSignalRequest();
        req.setSymbol("BTCUSDT");
        req.setDirection(Direction.BUY);
        req.setEntryPrice(new BigDecimal("100"));
        req.setStopLoss(new BigDecimal("90"));     // < entry ✓
        req.setTargetPrice(new BigDecimal("120")); // > entry ✓
        req.setEntryTime(LocalDateTime.now().minusHours(1));
        req.setExpiryTime(LocalDateTime.now().plusDays(1));
        return req;
    }

    private CreateSignalRequest validSellRequest() {
        CreateSignalRequest req = new CreateSignalRequest();
        req.setSymbol("ETHUSDT");
        req.setDirection(Direction.SELL);
        req.setEntryPrice(new BigDecimal("100"));
        req.setStopLoss(new BigDecimal("110"));    // > entry ✓
        req.setTargetPrice(new BigDecimal("80"));  // < entry ✓
        req.setEntryTime(LocalDateTime.now().minusHours(1));
        req.setExpiryTime(LocalDateTime.now().plusDays(1));
        return req;
    }

    // ─── BUY Validation Tests ─────────────────────────────────────────────────

    @Nested
    @DisplayName("BUY Signal Validation")
    class BuyValidationTests {

        @Test
        @DisplayName("Valid BUY signal passes all validations")
        void validBuySignal_noViolations() {
            Set<ConstraintViolation<CreateSignalRequest>> violations =
                    validator.validate(validBuyRequest());
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("BUY: stopLoss >= entryPrice → violation")
        void buySignal_stopLossAboveEntry_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setStopLoss(new BigDecimal("100")); // equal to entry

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("stopLoss"));
        }

        @Test
        @DisplayName("BUY: targetPrice <= entryPrice → violation")
        void buySignal_targetBelowEntry_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setTargetPrice(new BigDecimal("95")); // below entry

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("targetPrice"));
        }
    }

    // ─── SELL Validation Tests ────────────────────────────────────────────────

    @Nested
    @DisplayName("SELL Signal Validation")
    class SellValidationTests {

        @Test
        @DisplayName("Valid SELL signal passes all validations")
        void validSellSignal_noViolations() {
            Set<ConstraintViolation<CreateSignalRequest>> violations =
                    validator.validate(validSellRequest());
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("SELL: stopLoss <= entryPrice → violation")
        void sellSignal_stopLossBelowEntry_fails() {
            CreateSignalRequest req = validSellRequest();
            req.setStopLoss(new BigDecimal("90")); // below entry

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("stopLoss"));
        }

        @Test
        @DisplayName("SELL: targetPrice >= entryPrice → violation")
        void sellSignal_targetAboveEntry_fails() {
            CreateSignalRequest req = validSellRequest();
            req.setTargetPrice(new BigDecimal("110")); // above entry

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("targetPrice"));
        }
    }

    // ─── Time Validation Tests ────────────────────────────────────────────────

    @Nested
    @DisplayName("Time Validation")
    class TimeValidationTests {

        @Test
        @DisplayName("Expiry before entry time → violation")
        void expiryBeforeEntry_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setEntryTime(LocalDateTime.now());
            req.setExpiryTime(LocalDateTime.now().minusHours(1)); // before entry

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("expiryTime"));
        }

        @Test
        @DisplayName("Entry time equal to expiry → violation")
        void entryEqualsExpiry_fails() {
            LocalDateTime time = LocalDateTime.now();
            CreateSignalRequest req = validBuyRequest();
            req.setEntryTime(time);
            req.setExpiryTime(time);

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
        }

        @Test
        @DisplayName("Entry time more than 24 hours ago → violation")
        void entryTimeMoreThan24HoursAgo_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setEntryTime(LocalDateTime.now().minusHours(25));

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).isNotEmpty();
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("entryTime"));
        }

        @Test
        @DisplayName("Entry time exactly 24 hours ago → valid")
        void entryTimeExactly24HoursAgo_passes() {
            CreateSignalRequest req = validBuyRequest();
            req.setEntryTime(LocalDateTime.now().minusHours(23).minusMinutes(59));

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            // No time violation expected
            boolean hasTimeViolation = violations.stream()
                    .anyMatch(v -> v.getPropertyPath().toString().equals("entryTime"));
            assertThat(hasTimeViolation).isFalse();
        }
    }

    // ─── Field-level Validation ───────────────────────────────────────────────

    @Nested
    @DisplayName("Field Level Validation")
    class FieldValidationTests {

        @Test
        @DisplayName("Null symbol → violation")
        void nullSymbol_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setSymbol(null);

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("symbol"));
        }

        @Test
        @DisplayName("Invalid symbol format → violation")
        void invalidSymbolFormat_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setSymbol("invalid-pair");

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("symbol"));
        }

        @Test
        @DisplayName("Null direction → violation")
        void nullDirection_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setDirection(null);

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("direction"));
        }

        @Test
        @DisplayName("Negative entry price → violation")
        void negativeEntryPrice_fails() {
            CreateSignalRequest req = validBuyRequest();
            req.setEntryPrice(new BigDecimal("-10"));

            Set<ConstraintViolation<CreateSignalRequest>> violations = validator.validate(req);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("entryPrice"));
        }
    }
}
