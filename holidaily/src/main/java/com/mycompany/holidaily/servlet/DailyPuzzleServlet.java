package com.mycompany.holidaily.servlet;

import com.google.gson.JsonObject;
import com.mycompany.holidaily.dao.PuzzleDAO;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

// Retrieves a puzzle for the daily challenge.
@WebServlet("/api/daily-puzzle")
public class DailyPuzzleServlet extends HttpServlet {
    private final PuzzleDAO puzzleDAO = new PuzzleDAO();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        response.setContentType(
                "application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        JsonObject result = new JsonObject();

        try {
            JsonObject puzzle =
                    puzzleDAO.findRandomThemedPuzzle();
            if (puzzle == null) {
                response.setStatus(
                        HttpServletResponse.SC_NOT_FOUND);
                result.addProperty("success", false);
                result.addProperty(
                        "error",
                        "No puzzle found for the upcoming holiday.");
            } else {
                result.addProperty("success", true);
                result.add("puzzle", puzzle);
            }
        } catch (SQLException e) {
            log("Unable to retrieve daily puzzle", e);
            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            result.addProperty("success", false);
            result.addProperty(
                    "error", "Unable to retrieve daily puzzle.");
        }
        response.getWriter().print(result.toString());
    }
}