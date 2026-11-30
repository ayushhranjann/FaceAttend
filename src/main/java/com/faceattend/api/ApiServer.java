package com.faceattend.api;

import com.faceattend.model.Role;
import com.faceattend.model.User;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

import java.io.IOException;
import java.util.Map;

/** Embedded Jetty server that exposes the servlet API on localhost. */
public final class ApiServer {

    public static final int PORT = 8080;
    private static Server server;

    private ApiServer() {
    }

    public static synchronized void start() throws Exception {
        if (server != null && server.isRunning()) {
            return;
        }
        server = new Server(PORT);
        ServletContextHandler ctx = new ServletContextHandler(ServletContextHandler.SESSIONS);
        ctx.setContextPath("/");
        ctx.addServlet(new ServletHolder(new LoginServlet()), "/api/login");
        ctx.addServlet(new ServletHolder(new LogoutServlet()), "/api/logout");
        ctx.addServlet(new ServletHolder(new MeServlet()), "/api/me");
        ctx.addServlet(new ServletHolder(new StudentServlet()), "/api/students");
        ctx.addServlet(new ServletHolder(new AttendanceServlet()), "/api/attendance/*");
        server.setHandler(ctx);
        server.start();
    }

    /** GET /api/me returns the logged-in user (any role). */
    static class MeServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            User user = RoleGuard.require(req, resp, Role.values());
            if (user == null) {
                return;
            }
            Json.write(resp, 200, Map.of("username", user.getUsername(), "role", user.getRole().name()));
        }
    }
}