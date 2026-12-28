package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.NeoKitLogger;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.prefs.Preferences;

public class EncryptionServiceImpl implements EncryptionService {

    private static final Preferences PREFS = Preferences.userNodeForPackage(EncryptionServiceImpl.class);
    private static final String MASTER_KEY_ALIAS = "neokit_master_key";

    public EncryptionServiceImpl() {
        ServiceRegistry.getInstance().register(EncryptionService.class, this);
    }

    @Override
    public String encrypt(String plaintext) {
        try {
            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            NeoKitLogger.error("Encryption failed", e);
            return plaintext;
        }
    }

    @Override
    public String decrypt(String encrypted) {
        try {
            SecretKey key = getOrCreateKey();
            byte[] combined = Base64.getDecoder().decode(encrypted);
            byte[] iv = new byte[12];
            byte[] ciphertext = new byte[combined.length - 12];
            System.arraycopy(combined, 0, iv, 0, 12);
            System.arraycopy(combined, 12, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception e) {
            NeoKitLogger.error("Decryption failed", e);
            return "";
        }
    }

    private static SecretKey getOrCreateKey() {
        try {
            String encoded = PREFS.get(MASTER_KEY_ALIAS, null);
            if (encoded != null) {
                return new SecretKeySpec(Base64.getDecoder().decode(encoded), "AES");
            }
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(256);
            SecretKey key = kg.generateKey();
            PREFS.put(MASTER_KEY_ALIAS, Base64.getEncoder().encodeToString(key.getEncoded()));
            return key;
        } catch (Exception e) {
            NeoKitLogger.error("Failed to get master key", e);
            return new SecretKeySpec(new byte[32], "AES");
        }
    }
}
