package com.zuvomo.trading.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = SignalPricesValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSignalPrices {
    String message() default "Invalid price configuration for the given direction";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
