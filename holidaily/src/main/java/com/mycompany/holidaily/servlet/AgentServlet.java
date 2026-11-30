package com.mycompany.holidaily.servlet;

import com.google.gson.*;
import com.mycompany.holidaily.agent.AgentToolExecutor;
import com.mycompany.holidaily.agent.GeminiClient;
import com.mycompany.holidaily.dao.AgentLogDAO;
import com.mycompany.holidaily.agent.AgentClient;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "AgentServlet",
        urlPatterns = {"/api/agent"})
public class AgentServlet extends HttpServlet {

    private final AgentClient agentClient = new GeminiClient();

    private final AgentToolExecutor executor =
            new AgentToolExecutor();

    private final AgentLogDAO logDAO = new AgentLogDAO();

    // Stops the AI from running forever
    private static final int MAX_ROUNDS = 12;
    private static final int MAX_TOOL_CALLS = 10;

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

        boolean allowSave = false;

        String submittedStart = null;
        String submittedGoal = null;

        boolean puzzleSaved = false;

        try {

            String contentType = request.getContentType();

            if (contentType != null
                    && contentType.toLowerCase(Locale.ROOT)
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

                // Check whether the user requested submission
                allowSave = body.has("submitPuzzle")
                        && body.get("submitPuzzle").isJsonPrimitive()
                        && body.get("submitPuzzle")
                                .getAsJsonPrimitive().isBoolean()
                        && body.get("submitPuzzle").getAsBoolean();

                if (allowSave) {

                    // Make sure both submitted words are strings
                    if (!body.has("start")
                            || !body.has("end")
                            || !body.get("start").isJsonPrimitive()
                            || !body.get("end").isJsonPrimitive()
                            || !body.get("start")
                                    .getAsJsonPrimitive().isString()
                            || !body.get("end")
                                    .getAsJsonPrimitive().isString()) {

                        sendError(response, 400,
                                "Missing or invalid puzzle words");

                        return;
                    }

                    submittedStart = body.get("start")
                            .getAsString()
                            .trim().toUpperCase(Locale.ROOT);

                    submittedGoal = body.get("end")
                            .getAsString()
                            .trim().toUpperCase(Locale.ROOT);
                }

            } else {

                goal = request.getParameter("goal");
            }

        } catch (Exception e) {

            sendError(response, 400, "Invalid request body");
            return;
        }

        // Validate the user's goal
        if (goal == null || goal.trim().isEmpty()
                || goal.length() > 500) {

            sendError(response, 400,
                    "Goal must contain 1 to 500 characters");

            return;
        }

        // Validate explicitly submitted puzzle words
        if (allowSave) {

            if (submittedStart == null
                    || submittedGoal == null
                    || !submittedStart.matches("[A-Z]{5}")
                    || !submittedGoal.matches("[A-Z]{5}")
                    || submittedStart.equals(submittedGoal)) {

                sendError(response, 400,
                        "Invalid submitted puzzle words");

                return;
            }

            // Use a controlled goal for puzzle submissions
            goal = "Validate and submit a word ladder puzzle from "
                    + submittedStart + " to " + submittedGoal
                    + ". Complete every required validation "
                    + "before saving the puzzle.";
        }
        
     // State-changing requests must use JSON
        if (allowSave) {

            String contentType = request.getContentType();

            if (contentType == null
                    || !contentType.toLowerCase(Locale.ROOT)
                            .startsWith("application/json")) {

                sendError(response, 415,
                        "Puzzle submissions require JSON");

                return;
            }
        }

        // Step 3: Start the conversation
        JsonArray conversation =
                agentClient.startConversation(goal);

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
                        agentClient.requestNextAction(conversation);

             // Retrieve tool calls using the shared client interface.
                JsonArray calls =
                        agentClient.getToolCalls(modelContent);

                JsonArray observations = new JsonArray();

                boolean requestedTool = calls.size() > 0;

                for (JsonElement element : calls) {

                    JsonObject call = element.getAsJsonObject();

                        // Prevent too many tool calls
                        if (toolCount >= MAX_TOOL_CALLS) {

                            finalMessage =
                                    "Maximum tool calls reached.";

                            finished = true;
                            break;
                        }

                        String toolName =
                                call.get("name").getAsString();

                        JsonObject args =
                                call.getAsJsonObject("arguments");

                        JsonObject observation;

                        boolean toolSuccess = true;

                        // Act: Execute the requested tool
                        try {

                            // Puzzle insertion requires extra checks
                            if ("addUserPuzzle".equals(toolName)) {

                                if (puzzleSaved) {

                                    throw new IllegalArgumentException(
                                            "A puzzle was already saved "
                                            + "during this request");
                                }

                                observation = executor.addUserPuzzle(
                                        args,
                                        userId,
                                        toolHistory,
                                        submittedStart,
                                        submittedGoal,
                                        allowSave);

                                puzzleSaved = observation.has("saved")
                                        && observation.get("saved")
                                                .getAsBoolean();

                            } else {

                                // Execute a normal read-only tool
                                observation =
                                        executor.execute(toolName, args);
                            }

                            // Check whether the tool succeeded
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

                     // Ready the observation in a shared format
                        
                        JsonObject toolObservation = new JsonObject();

                        toolObservation.addProperty("name", toolName);

                        toolObservation.add("result", observation);

                        if (call.has("id")) {

                            toolObservation.add("id", call.get("id"));
                        }

                        observations.add(toolObservation);
                        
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

                        // Stop once the puzzle has been saved
                        if (puzzleSaved) {

                            finalMessage =
                                    "Puzzle successfully validated "
                                    + "and saved to the database.";

                            success = true;
                            finished = true;

                            break;
                        }
                }
                if (finished) {
                    break;
                }

                if (requestedTool) {

                    // Let the provider format the observations.
                    agentClient.addObservations(
                            conversation, observations);

                } else {

                    // Retrieve the final response.
                    finalMessage =
                            agentClient.getMessage(modelContent);
                    
                    success = toolCount > 0
                            && !finalMessage.trim().isEmpty();

                    // A submission is not successful unless
                    // the puzzle was actually saved
                    if (allowSave && !puzzleSaved) {

                        finalMessage =
                                "Puzzle submission was not completed.";

                        success = false;
                    }

                    finished = true;
                }
            }
        } catch (SQLException e) {

            log("Agent logging failed", e);

            // Insertion may have succeeded before logging failed
            if (puzzleSaved) {

                finalMessage =
                        "Puzzle was saved, but agent logging failed.";

            } else {

                finalMessage = "Agent logging failed.";
            }

            success = false;

        } catch (IOException | RuntimeException e) {

            log("Agent request failed", e);

            finalMessage =
                    "Agent request failed. Check server logs.";

            success = false;
        }

        // Handle the maximum number of rounds
        if (finalMessage.trim().isEmpty()) {

            finalMessage =
                    "The agent reached its maximum number of rounds.";

            success = false;
        }

        // Step 5: Return the agent result
        JsonObject result = new JsonObject();

        result.addProperty("success",
                allowSave ? puzzleSaved && success : success);

        result.addProperty("puzzleSaved", puzzleSaved);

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
        result.addProperty("puzzleSaved", false);
        result.addProperty("error", message);

        response.setStatus(status);

        response.getWriter().print(result.toString());
    }
}