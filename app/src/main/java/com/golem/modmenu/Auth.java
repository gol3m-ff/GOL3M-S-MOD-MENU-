package com.golem.modmenu;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Login check. Username and password are combined and run through PBKDF2-HMAC-SHA256 with a
 * random salt and a high iteration count, so each guess is slow. Only the result is stored.
 *
 * Be realistic about what this protects: the salt and hash ship inside the APK, so a short or
 * guessable password can still be cracked offline by someone who has the file. Use a long
 * password, and generate new values with tools/make_auth_hash.py (see README).
 *
 * Call check() from a background thread; it takes around a second on purpose.
 */
final class Auth {
    private static final String SALT_HEX = "9f3c1a7e5b2d48c6a0e17f64d3b95c82";
    private static final int ITERATIONS = 600000;
    private static final String HASH_HEX = "f03711aa452112ede70e567f6cb1dcb053d50acbd7304858634fb989647f6b40";

    private Auth() {}

    /** Returns true only for the exact username (surrounding spaces ignored) and password. */
    static boolean check(String username, char[] password) {
        char[] combined = new char[0];
        PBEKeySpec spec = null;
        byte[] derived = null;
        try {
            String user = username.trim();
            combined = new char[user.length() + 1 + password.length];
            user.getChars(0, user.length(), combined, 0);
            combined[user.length()] = '\n';
            System.arraycopy(password, 0, combined, user.length() + 1, password.length);

            spec = new PBEKeySpec(combined, fromHex(SALT_HEX), ITERATIONS, 256);
            derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            // Constant-time comparison.
            return MessageDigest.isEqual(derived, fromHex(HASH_HEX));
        } catch (GeneralSecurityException | RuntimeException e) {
            return false; // fail closed
        } finally {
            Arrays.fill(combined, '\0');
            if (spec != null) spec.clearPassword();
            if (derived != null) Arrays.fill(derived, (byte) 0);
        }
    }

    private static byte[] fromHex(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++)
            out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        return out;
    }
}
