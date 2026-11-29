package com.mycompany.holidaily.servlet;

import com.google.gson.*;
import com.mycompany.holidaily.agent.AgentToolExecutor;
import com.mycompany.holidaily.agent.GeminiClient;
import com.mycompany.holidaily.dao.AgentLogDAO;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "AgentServlet",
        urlPatterns = {"/api/agent"})
public class AgentServlet extends HttpServlet {
    private final GeminiClient gemini = new GeminiClient();
    private final AgentToolExecutor executor =
            new AgentToolExecutor();
    private final AgentLogDAO logDAO = new AgentLogDAO();

    // Stops the ai from running forever
    private static final int MAX_ROUNDS = 8;
    private static final int MAX_TOOL_CALLS = 8;

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        response.setContentType(
                "application/json;charset=UTF-8");

        response.setHeader("Cache-Control", "no-store");

        // Step 1: Make sure the user is logged in
        HttpSession session = request.getSession(false);

        if (session == null
                || !(session.getAttribute("userId")
                        instanceof Integer)) {
            sendError(response, 401, "Not logged in");
            return;
        }

        int userId = (Integer)
                session.getAttribute("userId");

        if (userId <= 0) {
            sendError(response, 401, "Invalid user");
            return;
        }

        // Step 2: Read the user's goal
        String goal;
        try {
            String contentType = request.getContentType();
            if (contentType != null
                    && contentType.toLowerCase()
                            .startsWith("application/json")) {

                JsonObject body = JsonParser
                        .parseReader(request.getReader())
                        .getAsJsonObject();

                goal = body.has("goal")
                        && body.get("goal").isJsonPrimitive()
                        && body.get("goal")
                                .getAsJsonPrimitive().isString()
                        ? body.get("goal").getAsString()
                        : null;

            } else {
                goal = request.getParameter("goal");
            }
        } catch (Exception e) {
            sendError(response, 400, "Invalid request body");
            return;
        }

        if (goal == null || goal.trim().isEmpty()
                || goal.length() > 500) {

            sendError(response, 400,
                    "Goal must contain 1 to 500 characters");
            return;
        }

        // Step 3: Start the conversation
        JsonArray conversation =
                gemini.startConversation(goal);

        JsonArray toolHistory = new JsonArray();

        String finalMessage = "";

        boolean success = false;
        boolean finished = false;

        int toolCount = 0;

        // Step 4: Plan, act, and observe
        try {
            for (int round = 0;
                    round < MAX_ROUNDS && !finished;
                    round++) {

                // Plan: Ask Gemini what to do next
                JsonObject modelContent =
                        gemini.requestNextAction(conversation);

                // Preserve Gemini's complete response
                conversation.add(modelContent);

                JsonArray parts =
                        modelContent.getAsJsonArray("parts");

                JsonArray observationParts = new JsonArray();

                boolean requestedTool = false;

                StringBuilder message = new StringBuilder();

                for (JsonElement element : parts) {
                    JsonObject part = element.getAsJsonObject();
                    if (part.has("functionCall")) {
                        requestedTool = true;

                        if (toolCount >= MAX_TOOL_CALLS) {
                            finalMessage =
                                    "Maximum tool calls reached.";

                            finished = true;
                            break;
                        }

                        JsonObject call =
                                part.getAsJsonObject("functionCall");

                        String toolName =
                                call.get("name").getAsString();

                        JsonObject args =
                                call.has("args")
                                && call.get("args").isJsonObject()
                                ? call.getAsJsonObject("args")
                                : new JsonObject();

                        JsonObject observation;

                        boolean toolSuccess = true;

                        // Act: Execute the requested tool
                        try {
                            observation =
                                    executor.execute(toolName, args);
                            if (observation.has("result")
                                    && !observation.get("result")
                                            .getAsBoolean()) {
                                toolSuccess = false;
                            }
                        } catch (IllegalArgumentException e) {
                            observation = new JsonObject();

                            observation.addProperty(
                                    "error", e.getMessage());
                            toolSuccess = false;
                        } catch (SQLException | IllegalStateException e) {
                            observation = new JsonObject();
                            observation.addProperty(
                                    "error", "Database error");
                            toolSuccess = false;
                            log("Agent database error", e);
                        }

                        // Log every tool call
                        logDAO.logToolCall(
                                userId,
                                toolName,
                                args.toString(),
                                observation.toString());
                        toolCount++;

                        // Save the call for the response
                        JsonObject historyEntry =
                                new JsonObject();
                        historyEntry.addProperty(
                                "step", toolCount);
                        historyEntry.addProperty(
                                "toolCalled", toolName);
                        historyEntry.add("arguments", args);
                        historyEntry.add(
                                "observation", observation);
                        historyEntry.addProperty(
                                "success", toolSuccess);
                        toolHistory.add(historyEntry);

                        // Observe: Prepare the tool result to send back to Gemini
                        JsonObject functionResponse =
                                new JsonObject();
                        functionResponse.addProperty(
                                "name", toolName);
                        functionResponse.add(
                                "response", observation);
                        // Preserve the call ID if Gemini gave one
                        if (call.has("id")) {
                            functionResponse.add(
                                    "id", call.get("id"));
                        }
                        JsonObject observationPart =
                                new JsonObject();
                        observationPart.add(
                                "functionResponse",
                                functionResponse);
                        observationParts.add(observationPart);
                        System.out.println(
                                "Agent step " + toolCount
                                + ": " + toolName
                                + " - " + observation);

                        // Stop if a validation tool fails
                        if (!toolSuccess) {
                            finalMessage =
                                    "Validation failed during "
                                    + toolName
                                    + ". Review the tool result.";
                            finished = true;
                            break;
                        }
                    } else if (part.has("text")) {

                        // Do not include thought bits
                        if (!part.has("thought")
                                || !part.get("thought")
                                        .getAsBoolean()) {
                            message.append(
                                    part.get("text").getAsString());
                        }
                    }
                }

                if (finished) {
                    break;
                }
                if (requestedTool) {
                    // Send observations back to Gemini during the next loop
                    JsonObject observationContent =
                            new JsonObject();
                    observationContent.addProperty(
                            "role", "user");
                    observationContent.add(
                            "parts", observationParts);
                    conversation.add(observationContent);

                } else {
                    // Gemini has finished with tools
                    finalMessage = message.toString();
                    success = toolCount > 0
                            && !finalMessage.trim().isEmpty();
                    finished = true;
                }
            }
        } catch (SQLException e) {
            log("Agent logging failed", e);
            finalMessage = "Agent logging failed.";
            success = false;

        } catch (IOException | RuntimeException e) {
            log("Agent request failed", e);
            finalMessage =
                    "Agent request failed. Check server logs.";

            success = false;
        }
        if (finalMessage.trim().isEmpty()) {
            finalMessage =
                    "The agent reached its maximum number of rounds.";

            success = false;
        }

        // Step 5: Return the agent result
        JsonObject result = new JsonObject();

        result.addProperty("success", success);
        result.addProperty("goal", goal);
        result.addProperty("toolCount", toolCount);
        result.add("toolCalls", toolHistory);
        result.addProperty("message", finalMessage);

        response.getWriter().print(result.toString());
    }
    // General error function
    private void sendError(
            HttpServletResponse response,
            int status,
            String message) throws IOException {
        JsonObject result = new JsonObject();

        result.addProperty("success", false);
        result.addProperty("error", message);

        response.setStatus(status);

        response.getWriter().print(result.toString());
    }
}