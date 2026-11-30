package com.faceattend.api;

import com.faceattend.dao.StudentDAO;
import com.faceattend.dao.StudentDAOImpl;
import com.faceattend.model.Role;
import com.faceattend.model.Student;
import com.faceattend.service.EnrollmentService;
import com.faceattend.util.EnrollmentException;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /api/students (any role) lists students; POST /api/students (admin, teacher) enrolls one. */
public class StudentServlet extends HttpServlet {

    private final StudentDAO studentDAO = new StudentDAOImpl();
    private final EnrollmentService enrollmentService = new EnrollmentService(studentDAO);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (RoleGuard.require(req, resp, Role.values()) == null) {
            return;
        }
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Student s : studentDAO.findAll()) {
                out.add(toMap(s));
            }
            Json.write(resp, 200, out);
        } catch (SQLException e) {
            Json.error(resp, 500, "Database error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (RoleGuard.require(req, resp, Role.ADMIN, Role.TEACHER) == null) {
            return;
        }
        JsonObject body = Json.readObject(req);
        if (body == null || !body.has("rollNumber") || !body.has("fullName") || !body.has("classSection")) {
            Json.error(resp, 400, "rollNumber, fullName and classSection are required");
            return;
        }
        try {
            Student s = enrollmentService.enroll(
                    body.get("rollNumber").getAsString(),
                    body.get("fullName").getAsString(),
                    body.get("classSection").getAsString());
            Json.write(resp, 201, toMap(s));
        } catch (EnrollmentException e) {
            Json.error(resp, 400, e.getMessage());
        }
    }

    private static Map<String, Object> toMap(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("studentId", s.getStudentId());
        m.put("rollNumber", s.getRollNumber());
        m.put("fullName", s.getFullName());
        m.put("classSection", s.getClassSection());
        m.put("enrolledOn", String.valueOf(s.getEnrolledOn())); // LocalDate -> text, Gson can't do it directly
        m.put("active", s.isActive());
        return m;
    }
}