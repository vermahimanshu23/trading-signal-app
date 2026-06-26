package com.zuvomo.trading.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = SignalTimeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSignalTime {
    String message() default "Invalid time configuration";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
