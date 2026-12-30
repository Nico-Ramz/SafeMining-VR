package org.example.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.example.dto.SimulacionVrNivelesSubmitDTO;

import java.util.Map;

public class SinPropiedadesDesconocidasValidator implements ConstraintValidator<SinPropiedadesDesconocidas, SimulacionVrNivelesSubmitDTO> {

    @Override
    public boolean isValid(SimulacionVrNivelesSubmitDTO dto, ConstraintValidatorContext context) {
        if (dto == null || dto.getPropiedadesDesconocidas() == null || dto.getPropiedadesDesconocidas().isEmpty()) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        for (String propName : dto.getPropiedadesDesconocidas().keySet()) {
            String mensaje = "Score o campo '" + propName + "' no reconocido";
            context.buildConstraintViolationWithTemplate(mensaje)
                    .addConstraintViolation();
        }

        return false;
    }
}
