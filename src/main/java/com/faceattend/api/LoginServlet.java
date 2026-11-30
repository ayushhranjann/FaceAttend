package com.faceattend.api;

import com.faceattend.dao.UserDAO;
import com.faceattend.dao.UserDAOImpl;
import com.faceattend.model.User;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** POST /api/login with {"username":"..","password":".."} starts a session. */
public class LoginServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAOImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonObject body = Json.readObject(req);
        if (body == null || !body.has("username") || !body.has("password")) {
            Json.error(resp, 400, "username and password are required");
            return;
        }
        try {
            User user = userDAO.authenticate(
                    body.get("username").getAsString().trim(),
                    body.get("password").getAsString());
            if (user == null) {
                Json.error(resp, 401, "Invalid username or password");
                return;
            }
            HttpSession old = req.getSession(false);
            if (old != null) {
                old.invalidate(); // fresh session on every login
            }
            req.getSession(true).setAttribute(RoleGuard.SESSION_USER, user);

            // Never send the password hash back to the client.
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("userId", user.getUserId());
            out.put("username", user.getUsername());
            out.put("role", user.getRole().name());
            out.put("display", user.describe());
            Json.write(resp, 200, out);
        } catch (SQLException e) {
            Json.error(resp, 500, "Database error");
        }
    }
}