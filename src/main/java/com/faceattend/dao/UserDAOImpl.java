package com.faceattend.dao;

import com.faceattend.db.DBConnection;
import com.faceattend.model.Role;
import com.faceattend.model.User;
import com.faceattend.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAOImpl implements UserDAO {
    @Override
    public User authenticate(String username, String password) throws SQLException {
        // Fetch by username only; the password is checked in Java against the BCrypt hash.
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password"))) {
                    return new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("full_name"),
                            Role.valueOf(rs.getString("role"))
                    );
                }
                return null;
            }
        }
    }
    }

