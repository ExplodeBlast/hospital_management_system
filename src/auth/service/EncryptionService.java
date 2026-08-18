package auth.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Hashes passwords with SHA-256 so plain text is never stored in users.txt.
 */
public class EncryptionService {

    private EncryptionService() {
        throw new AssertionError("no instances");
    }

    private static String algorithm = "SHA-256";

    /**
     * Hashes the provided plain text using the specified hashing algorithm.
     * @param plainText The plain text to be hashed.
     * @return The hashed representation of the plain text.
     */
    public static String hash (String plainText){
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] hashBytes = digest.digest(plainText.getBytes());

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes){
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e){
            throw new RuntimeException("Hashing algorithm not available", e);
        }
    }
}
