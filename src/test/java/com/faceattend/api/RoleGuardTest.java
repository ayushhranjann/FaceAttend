package com.faceattend.api;

import com.faceattend.model.Role;
import com.faceattend.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleGuardTest {

    private User userWith(Role role) {
        return new User("someone", "hash", "Test User", role);
    }

    @Test
    void teacherIsAllowedWhenRoleIsListed() {
        assertTrue(RoleGuard.isAllowed(userWith(Role.TEACHER), Role.ADMIN, Role.TEACHER));
    }

    @Test
    void inspectorIsBlockedFromTeacherOnlyAction() {
        assertFalse(RoleGuard.isAllowed(userWith(Role.INSPECTOR), Role.TEACHER));
    }

    @Test
    void nullUserIsBlocked() {
        assertFalse(RoleGuard.isAllowed(null, Role.values()));
    }

    @Test
    void userWithNoRoleIsBlocked() {
        assertFalse(RoleGuard.isAllowed(new User(), Role.values()));
    }
}