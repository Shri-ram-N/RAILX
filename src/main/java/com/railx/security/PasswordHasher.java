package com.railx.security;

public interface PasswordHasher {
    
    String hash(String password);

    boolean verify(String password, String hashedPassword);
}
