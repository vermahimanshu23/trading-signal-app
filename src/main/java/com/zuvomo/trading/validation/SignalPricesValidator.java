package com.zuvomo.trading.validation;

import com.zuvomo.trading.dto.request.CreateSignalRequest;
import com.zuvomo.trading.enums.Direction;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SignalPricesValidator implements ConstraintValidator<ValidSignalPrices, CreateSignalRequest> {

    @Override
    public boolean isValid(CreateSignalRequest request, ConstraintValidatorContext context) {
        if (request == null) return true;
        if (request.getDirection() == null
                || request.getEntryPrice() == null
                || request.getStopLoss() == null
                || request.getTargetPrice() == null) {
            // individual field validators will catch nulls
            return true;
        }

        context.disableDefaultConstraintViolation();

        if (request.getDirection() == Direction.BUY) {
            return validateBuy(request, context);
        } else {
            return validateSell(request, context);
        }
    }

    private boolean validateBuy(CreateSignalRequest req, ConstraintValidatorContext ctx) {
        boolean valid = true;

        // BUY: stopLoss < entryPrice
        if (req.getStopLoss().compareTo(req.getEntryPrice()) >= 0) {
            ctx.buildConstraintViolationWithTemplate(
                    "BUY signal: Stop Loss must be less than Entry Price")
                    .addPropertyNode("stopLoss")
                    .addConstraintViolation();
            valid = false;
        }

        // BUY: targetPrice > entryPrice
        if (req.getTargetPrice().compareTo(req.getEntryPrice()) <= 0) {
            ctx.buildConstraintViolationWithTemplate(
                    "BUY signal: Target Price must be greater than Entry Price")
                    .addPropertyNode("targetPrice")
                    .addConstraintViolation();
            valid = false;
        }

        return valid;
    }

    private boolean validateSell(CreateSignalRequest req, ConstraintValidatorContext ctx) {
        boolean valid = true;

        // SELL: stopLoss > entryPrice
        if (req.getStopLoss().compareTo(req.getEntryPrice()) <= 0) {
            ctx.buildConstraintViolationWithTemplate(
                    "SELL signal: Stop Loss must be greater than Entry Price")
                    .addPropertyNode("stopLoss")
                    .addConstraintViolation();
            valid = false;
        }

        // SELL: targetPrice < entryPrice
        if (req.getTargetPrice().compareTo(req.getEntryPrice()) >= 0) {
            ctx.buildConstraintViolationWithTemplate(
                    "SELL signal: Target Price must be less than Entry Price")
                    .addPropertyNode("targetPrice")
                    .addConstraintViolation();
            valid = false;
        }

        return valid;
    }
}
