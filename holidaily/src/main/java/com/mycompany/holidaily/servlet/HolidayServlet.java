package com.mycompany.holidaily.servlet;

import com.google.gson.Gson;
import com.mycompany.holidaily.dao.ThemeDAO;
import com.mycompany.holidaily.model.Theme;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "HolidayServlet", urlPatterns = {"/api/holliday"})
public class HolidayServlet extends HttpServlet {

    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        try {
            String param = request.getParameter("date");
            LocalDate day;

            if (param == null || param.isEmpty()) {
                day = LocalDate.now();
            } else {
                day = LocalDate.parse(param);
            }

            List<Theme> themes = new ThemeDAO().findByMonthDay(day.getMonthValue(), day.getDayOfMonth());
            boolean random = false;

            if (themes.isEmpty()) {
                Theme pick = new ThemeDAO().findRandomForDate(day);
                if (pick != null) {
                    themes = java.util.Collections.singletonList(pick);
                    random = true;
                }
            }

            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("date", day.toString());
            body.put("random", random);        // random holiday is picked when there is no holiday for the date
            body.put("themes", themes);
            out.print(gson.toJson(body));

        } catch (DateTimeParseException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"success\":false,\"error\":\"date must look like 2026-11-29\"}");
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"success\":false,\"error\":\"Database error\"}");
            log("ThemeServlet DB error", e);
        } finally {
            out.close();
        }
    }

}
