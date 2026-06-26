package com.zuvomo.trading.validation;

import com.zuvomo.trading.dto.request.CreateSignalRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class SignalTimeValidator implements ConstraintValidator<ValidSignalTime, CreateSignalRequest> {

    private static final long MAX_PAST_HOURS = 24;

    @Override
    public boolean isValid(CreateSignalRequest request, ConstraintValidatorContext context) {
        if (request == null) return true;
        if (request.getEntryTime() == null || request.getExpiryTime() == null) {
            return true; // individual @NotNull handles these
        }

        context.disableDefaultConstraintViolation();

        boolean valid = true;
        LocalDateTime now = LocalDateTime.now();

        // Entry time must not be more than 24 hours in the past
        LocalDateTime earliestAllowed = now.minusHours(MAX_PAST_HOURS);
        if (request.getEntryTime().isBefore(earliestAllowed)) {
            context.buildConstraintViolationWithTemplate(
                    "Entry time cannot be more than 24 hours in the past")
                    .addPropertyNode("entryTime")
                    .addConstraintViolation();
            valid = false;
        }

        // Expiry time must be after entry time
        if (!request.getExpiryTime().isAfter(request.getEntryTime())) {
            context.buildConstraintViolationWithTemplate(
                    "Expiry time must be after Entry time")
                    .addPropertyNode("expiryTime")
                    .addConstraintViolation();
            valid = false;
        }

        return valid;
    }
}
