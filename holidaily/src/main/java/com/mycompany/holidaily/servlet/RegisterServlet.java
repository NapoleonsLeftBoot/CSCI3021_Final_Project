/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package com.mycompany.holidaily.servlet;

import com.mycompany.holidaily.dao.UserDAO;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.mindrot.jbcrypt.BCrypt;

@WebServlet(name = "RegisterServlet", urlPatterns = {"/api/register"})
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        try {
            String username = request.getParameter("username");
            String password = request.getParameter("password");
            username = username == null ? null : username.trim();

            if (username == null || !username.matches("[A-Za-z0-9_]{3,50}")) {
                fail(response, out, 400, "Username must be 3-50 letters, digits, or underscores");
                return;
            }
            // BCrypt only uses the first 72 bytes, so reject anything longer
            if (password == null || password.length() < 8
                    || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                fail(response, out, 400, "Password must be 8 to 72 characters");
                return;
            }

            String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
            int id = new UserDAO().create(username, hash);
            out.print("{\"success\":true,\"userId\":" + id + "}");

        } catch (SQLIntegrityConstraintViolationException e) {
            fail(response, out, 409, "That username is taken");
        } catch (SQLException e) {
            fail(response, out, 500, "Database error");
            log("RegisterServlet DB error", e);
        } finally {
            out.close();
        }
    }

    private void fail(HttpServletResponse response, PrintWriter out, int status, String message) {
        response.setStatus(status);
        out.print("{\"success\":false,\"error\":\"" + message + "\"}");
    }
}
