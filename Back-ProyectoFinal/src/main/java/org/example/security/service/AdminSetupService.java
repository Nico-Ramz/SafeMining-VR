package org.example.security.service;

import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminSetupService {

    // Guarda el correo, el código y la fecha de expiración
    private final ConcurrentHashMap<String, SetupData> setupCache = new ConcurrentHashMap<>();

    public String generateAndSaveCode(String email) {
        String code = String.format("%06d", new Random().nextInt(999999));
        // Expira en 5 minutos
        setupCache.put(email, new SetupData(code, LocalDateTime.now().plusMinutes(5)));
        return code;
    }

    public boolean validateCode(String email, String code) {
        SetupData data = setupCache.get(email);
        if (data == null) return false;

        if (LocalDateTime.now().isAfter(data.expirationTime)) {
            setupCache.remove(email); // Limpiar si expiró
            return false;
        }

        boolean isValid = data.code.equals(code);
        if (isValid) {
            setupCache.remove(email); // Limpiar después de usarlo con éxito
        }
        return isValid;
    }

    private record SetupData(String code, LocalDateTime expirationTime) {}
}