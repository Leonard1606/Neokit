package de.neokit.launcher.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

public final class StringUtils {

    public static String generateOfflineUUID(String username) {
        try {
            String input = "OfflinePlayer:" + username;
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(input.getBytes());

            byte[] uuidBytes = new byte[16];
            System.arraycopy(hash, 0, uuidBytes, 0, 16);
            uuidBytes[6] = (byte) ((uuidBytes[6] & 0x0F) | 0x30);
            uuidBytes[8] = (byte) ((uuidBytes[8] & 0x3F) | 0x80);

            long mostSigBits = 0;
            long leastSigBits = 0;
            for (int i = 0; i < 8; i++) mostSigBits = (mostSigBits << 8) | (uuidBytes[i] & 0xFF);
            for (int i = 8; i < 16; i++) leastSigBits = (leastSigBits << 8) | (uuidBytes[i] & 0xFF);

            return new UUID(mostSigBits, leastSigBits).toString();
        } catch (NoSuchAlgorithmException e) {
            NeoKitLogger.warning("SHA-1 not available, using random UUID for offline mode");
            return UUID.randomUUID().toString();
        }
    }

    public static boolean isValidUUID(String uuid) {
        if (uuid == null || uuid.isEmpty()) return false;
        return uuid.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }

    private StringUtils() {}
}
