package org.example.security.service;

import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PasswordResetService {

    // Guarda el correo, el código y la fecha de expiración (10 minutos)
    private final ConcurrentHashMap<String, ResetData> resetCache = new ConcurrentHashMap<>();

    // Instancia unica reutilizada: evita crear un Random por llamada
    // (S2119) y usa una fuente criptograficamente segura (S2245).
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public String generateAndSaveCode(String email) {
        String code = String.format("%06d", SECURE_RANDOM.nextInt(1000000));
        resetCache.put(email, new ResetData(code, LocalDateTime.now().plusMinutes(10)));
        return code;
    }

    public boolean validateCode(String email, String code) {
        ResetData data = resetCache.get(email);
        if (data == null) return false;

        if (LocalDateTime.now().isAfter(data.expirationTime())) {
            resetCache.remove(email);
            return false;
        }

        boolean isValid = data.code().equals(code);
        if (isValid) {
            resetCache.remove(email); // Se borra tras usarse exitosamente
        }
        return isValid;
    }

    private record ResetData(String code, LocalDateTime expirationTime) {}
}