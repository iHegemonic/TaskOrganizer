package com.TaskOrganizer.TaskOrganizer.validation;

import com.TaskOrganizer.TaskOrganizer.dto.UserRegistrationDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordMatchesValidator implements ConstraintValidator<PasswordMatches, Object> {

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (!(value instanceof UserRegistrationDTO dto)) {
            return true;
        }
        String p1 = dto.getPassword();
        String p2 = dto.getConfirmPassword();
        if (p1 == null || p2 == null) return true;
        boolean matches = p1.equals(p2);
        if (!matches) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("Passwords do not match")
                    .addPropertyNode("confirmPassword")
                    .addConstraintViolation();
        }
        return matches;
    }
}