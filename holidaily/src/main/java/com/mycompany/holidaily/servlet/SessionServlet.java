package com.mycompany.holidaily.servlet;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.google.gson.JsonObject;

// Checks whether the current user is logged in.
@WebServlet("/api/session")
public class SessionServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");

        // Retrieve the existing session without creating one.
        HttpSession session = request.getSession(false);

        boolean authenticated = false;

        if (session != null) {

            Object userId = session.getAttribute("userId");

            authenticated = userId instanceof Integer
                    && (Integer) userId > 0;
        }

        JsonObject result = new JsonObject();

        result.addProperty("authenticated", authenticated);

        response.getWriter().print(result.toString());
    }
}