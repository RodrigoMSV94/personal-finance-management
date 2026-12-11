package com.personalfinancemanagement.application.port;

public interface AccountPort {
    boolean emailExists(String email);

    long create(String email, String passwordHash, String displayName);
}
