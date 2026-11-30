package com.faceattend.api;

import com.faceattend.model.Role;
import com.faceattend.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Server-side authorization: every protected endpoint calls require() first. */
public final class RoleGuard {

    static final String SESSION_USER = "user";

    private RoleGuard() {
    }

    /** Pure check, no HTTP involved, so it is easy to unit test. */
    public static boolean isAllowed(User user, Role... allowed) {
        if (user == null || user.getRole() == null) {
            return false;
        }
        for (Role r : allowed) {
            if (user.getRole() == r) {
                return true;
            }
        }
        return false;
    }

    /** Returns the logged-in user, or sends 401/403 and returns null. */
    static User require(HttpServletRequest req, HttpServletResponse resp, Role... allowed)
            throws IOException {
        HttpSession session = req.getSession(false);
        User user = (session == null) ? null : (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            Json.error(resp, 401, "Login required");
            return null;
        }
        if (!isAllowed(user, allowed)) {
            Json.error(resp, 403, "Role " + user.getRole() + " is not allowed to do this");
            return null;
        }
        return user;
    }
}