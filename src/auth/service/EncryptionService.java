package auth.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import common.constants.FileConstants;

public class EncryptionService {

    private EncryptionService() {
        throw new AssertionError("no instances");
    }

    private static final String ALGORITHM = "SHA-256";

    public static String hash(String plainText) {
        return hash(plainText, FileConstants.SALT_FOR_ENCRYPTION[0]);
    }

    public static String hash(String plainText, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] hashBytes = digest.digest((salt + plainText).getBytes());

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Hashing algorithm not available", e);
        }
    }
}
