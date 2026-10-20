package org.example.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SinPropiedadesDesconocidasValidator.class)
@Documented
public @interface SinPropiedadesDesconocidas {
    String message() default "Se detectaron propiedades o scores no reconocidos en la solicitud";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
