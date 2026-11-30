package com.faceattend.api;

import com.faceattend.dao.AttendanceDAO;
import com.faceattend.dao.AttendanceDAOImpl;
import com.faceattend.dao.StudentDAO;
import com.faceattend.dao.StudentDAOImpl;
import com.faceattend.model.AttendanceRecord;
import com.faceattend.model.Role;
import com.faceattend.model.Student;
import com.faceattend.model.User;
import com.faceattend.service.AttendanceService;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * GET  /api/attendance?date=YYYY-MM-DD  records for a day (any role, default today)
 * POST /api/attendance/scan             simulated face scan of everyone pending (teacher)
 * POST /api/attendance/manual           body {"presentIds":[1,2]}, ticked = PRESENT, rest ABSENT (teacher)
 */
public class AttendanceServlet extends HttpServlet {

    private final StudentDAO studentDAO = new StudentDAOImpl();
    private final AttendanceDAO attendanceDAO = new AttendanceDAOImpl();
    private final AttendanceService attendanceService = new AttendanceService(attendanceDAO);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (RoleGuard.require(req, resp, Role.values()) == null) {
            return;
        }
        try {
            String d = req.getParameter("date");
            LocalDate date = (d == null || d.isBlank()) ? LocalDate.now() : LocalDate.parse(d);
            List<Map<String, Object>> out = new ArrayList<>();
            for (AttendanceRecord r : attendanceDAO.findByDate(date)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("studentId", r.getStudentId());
                m.put("status", String.valueOf(r.getStatus()));
                m.put("matchConfidence", r.getMatchConfidence());
                m.put("markedBy", r.getMarkedBy());
                out.add(m);
            }
            Json.write(resp, 200, out);
        } catch (DateTimeParseException e) {
            Json.error(resp, 400, "date must be YYYY-MM-DD");
        } catch (SQLException e) {
            Json.error(resp, 500, "Database error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = RoleGuard.require(req, resp, Role.TEACHER);
        if (user == null) {
            return;
        }
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            List<Student> roster = pendingRoster();
            if (roster.isEmpty()) {
                Json.error(resp, 409, "Nobody is pending today");
                return;
            }
            if (path.equals("/scan")) {
                Json.write(resp, 200, attendanceService.scanSession(roster, user.getUserId()));
            } else if (path.equals("/manual")) {
                JsonObject body = Json.readObject(req);
                if (body == null || !body.has("presentIds") || !body.get("presentIds").isJsonArray()) {
                    Json.error(resp, 400, "presentIds (array) is required");
                    return;
                }
                Set<Integer> present = new HashSet<>();
                for (JsonElement e : body.getAsJsonArray("presentIds")) {
                    present.add(e.getAsInt());
                }
                Json.write(resp, 200, attendanceService.markSessionManual(roster, present, user.getUserId()));
            } else {
                Json.error(resp, 404, "Use /api/attendance/scan or /api/attendance/manual");
            }
        } catch (SQLException e) {
            Json.error(resp, 500, "Session failed and was rolled back: " + e.getMessage());
        }
    }

    /** Same rule as the Swing screen: students with no record today. */
    private List<Student> pendingRoster() throws SQLException {
        LocalDate today = LocalDate.now();
        List<Student> roster = new ArrayList<>();
        for (Student s : studentDAO.findAll()) {
            if (!attendanceDAO.existsForStudentOnDate(s.getStudentId(), today)) {
                roster.add(s);
            }
        }
        return roster;
    }
}