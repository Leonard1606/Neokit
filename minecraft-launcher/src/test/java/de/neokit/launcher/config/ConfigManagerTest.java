package de.neokit.launcher.config;

import de.neokit.launcher.service.EncryptionService;
import de.neokit.launcher.service.EncryptionServiceImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerTest {

    private static EncryptionService encryption;

    @BeforeAll
    static void setup() {
        encryption = new EncryptionServiceImpl();
    }

    @Test
    void testEncryptionDecryption() {
        String original = "test-secret-token-12345";
        String encrypted = encryption.encrypt(original);
        String decrypted = encryption.decrypt(encrypted);

        assertNotNull(encrypted);
        assertNotEquals(original, encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    void testEmptyStringEncryption() {
        String encrypted = encryption.encrypt("");
        String decrypted = encryption.decrypt(encrypted);
        assertEquals("", decrypted);
    }

    @Test
    void testSpecialCharactersEncryption() {
        String original = "token-with-special-chars: !@#$%^&*()_+{}|:\"<>?";
        String encrypted = encryption.encrypt(original);
        String decrypted = encryption.decrypt(encrypted);
        assertEquals(original, decrypted);
    }
}