package de.neokit.launcher.service;

public interface EncryptionService {
    String encrypt(String plaintext);
    String decrypt(String encrypted);
}
