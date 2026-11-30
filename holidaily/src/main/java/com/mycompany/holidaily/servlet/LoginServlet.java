package com.mycompany.holidaily.servlet;

import com.mycompany.holidaily.dao.UserDAO;
import com.mycompany.holidaily.model.User;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;

//right now just just
//uses get to get user info for temp login
@WebServlet(name = "LoginServlet", urlPatterns = {"/api/login"})
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        try {
            String username = request.getParameter("username");
            String password = request.getParameter("password");

            if (username != null) {
                username = username.trim();
            }

            // username can only have letters and numbers
            //pasword has to be less than 72 characters
            if (username == null || !username.matches("[A-Za-z0-9_]{3,50}")
                    || password == null || password.isEmpty()
                    || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                failedLogin(response, out, 400, "Valid username and password are required");
                return;
            }
            User user = new UserDAO().findByUsername(username);

            if (user == null || !passwordMatches(password, user.getPasswordHash())) {
                failedLogin(response, out, 401, "Invalid username or password");
                return;
            }

            HttpSession old = request.getSession(false);
            if (old != null) {
                old.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            out.print("{\"success\":true}");

        } catch (SQLException e) {
            failedLogin(response, out, 500, "Database error");
            log("LoginServlet DB error", e);
        } finally {
            out.close();
        }
    }

    private boolean passwordMatches(String password, String storedHash) {
        try {
            return BCrypt.checkpw(password, storedHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void failedLogin(HttpServletResponse response, PrintWriter out, int status, String message) {
        response.setStatus(status);
        out.print("{\"success\":false,\"error\":\"" + message + "\"}");
    }
}
