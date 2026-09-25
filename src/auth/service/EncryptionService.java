package auth.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import common.constants.FileConstants;

/**
 * Hashes passwords with SHA-256 + salt so plain text is never stored in users.txt.
 */
public class EncryptionService {

    private EncryptionService() {
        throw new AssertionError("no instances");
    }

    private static final String ALGORITHM = "SHA-256";

    /**
     * Hashes the provided plain text with the default salt.
     * @param plainText The plain text to be hashed.
     * @return The salted hash as a hex string.
     */
    public static String hash(String plainText) {
        return hash(plainText, FileConstants.SALT_FOR_ENCRYPTION[0]);
    }

    /**
     * Hashes the provided plain text with the specified salt.
     * @param plainText The plain text to be hashed.
     * @param salt The salt to prepend to the plain text before hashing.
     * @return The salted hash as a hex string.
     */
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
