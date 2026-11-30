package com.faceattend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashIsNotThePlainPassword() {
        String hash = PasswordUtil.hash("teacher123");
        assertNotEquals("teacher123", hash);
        assertTrue(hash.startsWith("$2"));   // BCrypt prefix
    }

    @Test
    void correctPasswordVerifies() {
        String hash = PasswordUtil.hash("teacher123");
        assertTrue(PasswordUtil.verify("teacher123", hash));
    }

    @Test
    void wrongPasswordFails() {
        String hash = PasswordUtil.hash("teacher123");
        assertFalse(PasswordUtil.verify("wrong-password", hash));
    }

    @Test
    void sameInputGivesDifferentHashesBecauseOfSalt() {
        String h1 = PasswordUtil.hash("teacher123");
        String h2 = PasswordUtil.hash("teacher123");
        assertNotEquals(h1, h2);
        assertTrue(PasswordUtil.verify("teacher123", h1));
        assertTrue(PasswordUtil.verify("teacher123", h2));
    }

    @Test
    void nullAndLegacyPlaintextAreRejected() {
        assertFalse(PasswordUtil.verify(null, PasswordUtil.hash("x")));
        assertFalse(PasswordUtil.verify("x", null));
        // an old plaintext value in the DB must never authenticate
        assertFalse(PasswordUtil.verify("teacher123", "teacher123"));
    }
}