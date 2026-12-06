package com.railx.service;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;
import de.mkammerer.argon2.Argon2Factory.Argon2Types;

public class Argon2PasswordHasher implements PasswordHasher{

    private final Argon2 argon = Argon2Factory.create(Argon2Types.ARGON2id);
    private static final int ITERATIONS = 3;
    private static final int MEMORY_KB = 65536;
    private static final int PARALLELISM = 1;

    @Override
    public String hash(String password) {
        if (password == null || password.isBlank()) throw new IllegalArgumentException("Password cannot be empty");
        char[] passwordChars = password.toCharArray();
        try {
            return argon.hash(ITERATIONS,MEMORY_KB,PARALLELISM,passwordChars);
        } 
        finally {
            argon.wipeArray(passwordChars);
        }
    }

    @Override
    public boolean verify(String password, String hashedPassword) {
        if (password == null || hashedPassword == null || hashedPassword.isBlank() || password.isBlank()) throw new IllegalArgumentException("Invalid Arguments");
        char[] passwordChars = password.toCharArray();
        try {
            return argon.verify(hashedPassword,passwordChars);
        } 
        finally{
            argon.wipeArray(passwordChars);
        }   
    }
}
