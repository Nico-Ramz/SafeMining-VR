export interface PasswordValidationResult {
  hasMinLength: boolean;
  hasUppercase: boolean;
  hasLowercase: boolean;
  hasDigit: boolean;
  hasSpecialChar: boolean;
  isValid: boolean;
}

export const EMAIL_REGEX = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
export const SPECIAL_CHAR_REGEX = /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/;

export function validateEmail(email: string): boolean {
  if (!email) return false;
  return EMAIL_REGEX.test(email.trim());
}

export function checkPasswordRequirements(password: string): PasswordValidationResult {
  const p = password || "";
  const hasMinLength = p.length >= 8;
  const hasUppercase = /[A-Z]/.test(p);
  const hasLowercase = /[a-z]/.test(p);
  const hasDigit = /\d/.test(p);
  const hasSpecialChar = SPECIAL_CHAR_REGEX.test(p);

  const isValid = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar;

  return {
    hasMinLength,
    hasUppercase,
    hasLowercase,
    hasDigit,
    hasSpecialChar,
    isValid,
  };
}

export function getPasswordErrorMessage(password: string): string | null {
  const res = checkPasswordRequirements(password);
  if (res.isValid) return null;
  if (!res.hasMinLength) return "La contraseña debe tener al menos 8 caracteres.";
  if (!res.hasUppercase) return "La contraseña debe contener al menos una letra mayúscula.";
  if (!res.hasLowercase) return "La contraseña debe contener al menos una letra minúscula.";
  if (!res.hasDigit) return "La contraseña debe contener al menos un número.";
  if (!res.hasSpecialChar) return "La contraseña debe contener al menos un carácter especial (!@#$%^&*...).";
  return "La contraseña no cumple con los requisitos de seguridad.";
}
