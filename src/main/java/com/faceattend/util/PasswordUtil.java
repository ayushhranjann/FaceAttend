package com.faceattend.util;

import org.mindrot.jbcrypt.BCrypt;

/** BCrypt helpers: passwords are stored only as salted hashes, never as plain text. */
public final class PasswordUtil {

    private static final int COST = 10;

    private PasswordUtil() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(COST));
    }

    public static boolean verify(String plain, String hash) {
        if (plain == null || hash == null || !hash.startsWith("$2")) {
            return false;
        }
        return BCrypt.checkpw(plain, hash);
    }
}