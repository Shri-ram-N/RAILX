package com.railx.service;

public interface PasswordHasher {
    
    String hash(String password);

    boolean verify(String password, String hashedPassword);
}
