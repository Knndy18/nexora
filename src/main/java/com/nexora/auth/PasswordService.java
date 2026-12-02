package com.nexora.auth;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordService {

    public String hash(String password) {
        validarPassword(password);
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    public boolean verificar(String password, String hash) {
        if (password == null || hash == null || hash.isBlank()) return false;
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public void validarPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
    }
}
