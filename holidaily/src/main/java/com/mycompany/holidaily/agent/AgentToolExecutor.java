package com.mycompany.holidaily.agent;

import com.google.gson.JsonObject;
import java.sql.SQLException;
import java.util.Locale;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mycompany.holidaily.dao.WordDAO;
import com.mycompany.holidaily.util.WordLadderUtil;
import com.mycompany.holidaily.model.Puzzle;
import com.mycompany.holidaily.dao.PuzzleDAO;

public class AgentToolExecutor {
    private final WordDAO wordDAO = new WordDAO();
    private final PuzzleDAO puzzleDAO = new PuzzleDAO();
    
    public JsonObject execute(
            String toolName, JsonObject args)
            throws SQLException {

    	// Gets the upcoming holiday from the database.
    	if ("getUpcomingTheme".equals(toolName)) {
    	    return getUpcomingTheme();
    	}
    	
    	// The scoring tool uses numbers instead of words
    	if ("calculateScore".equals(toolName)) {
    	    return calculateScore(args);
    	}
    	
    	// Records the AI's holiday relevance choice
    	if ("validateTheme".equals(toolName)) {
    	    return validateTheme(args);
    	}
    	
        // Only allow the tools that we implemented
        if (!"dictionaryCheck".equals(toolName)
                && !"profanityCheck".equals(toolName)
        		&& !"puzzleVerify".equals(toolName)
        		&& !"calculateSolution".equals(toolName)) {
            throw new IllegalArgumentException(
                    "Unsupported tool: " + toolName);
        }

        // Make sure the required arguments are provided
        if (args == null
                || !args.has("start")
                || !args.has("goal")
                || !args.get("start").isJsonPrimitive()
                || !args.get("goal").isJsonPrimitive()) {
            throw new IllegalArgumentException(
                    "Missing start or goal argument");
        }

        String start = args.get("start").getAsString()
                .trim().toUpperCase(Locale.ROOT);

        String goal = args.get("goal").getAsString()
                .trim().toUpperCase(Locale.ROOT);

        // Validate both words
        if (!start.matches("[A-Z]{5}")
                || !goal.matches("[A-Z]{5}")) {
            throw new IllegalArgumentException(
                    "Both words must contain exactly five letters");
        }

        JsonObject result = new JsonObject();
        result.addProperty("start", start);
        result.addProperty("goal", goal);
        
        // A word ladder requires two different words
        if (start.equals(goal)) {
            throw new IllegalArgumentException(
                    "Start and goal must be different words");
        }
        
		switch (toolName) {
        case "dictionaryCheck":
        	boolean startValid = 
        		wordDAO.isValidWord(start);
        	 boolean goalValid =
                     wordDAO.isValidWord(goal);

             result.addProperty("startValid", startValid);
             result.addProperty("goalValid", goalValid);

             result.addProperty("result",
                     startValid && goalValid);

             break;

         case "profanityCheck":
             boolean startBlocked =
                     wordDAO.isBlockedWord(start);

             boolean goalBlocked =
                     wordDAO.isBlockedWord(goal);

             result.addProperty("startBlocked", startBlocked);
             result.addProperty("goalBlocked", goalBlocked);

             result.addProperty("result",
                     !startBlocked && !goalBlocked);

             break;

         case "puzzleVerify":
             boolean possible =
                     WordLadderUtil.isWordLadder(start, goal);

             result.addProperty("possible", possible);
             result.addProperty("result", possible);

             break;

         case "calculateSolution":
             int length =
                     WordLadderUtil.getLadderLength(start, goal);

             result.addProperty("ladderLength", length);

             if (length == -1) {

                 result.addProperty("minimumSteps", -1);
                 result.addProperty("result", false);

             } else {

                 result.addProperty("minimumSteps", length - 1);
                 result.addProperty("result", true);
             }

             break;

         default:
             throw new IllegalArgumentException(
                     "Unsupported tool");
     }
     return result;
 }
    // Handles the scoring 
    private JsonObject calculateScore(JsonObject args) {
        if (args == null
                || !args.has("stepsTaken")
                || !args.has("minimumSteps")) {

            throw new IllegalArgumentException(
                    "Missing step counts");
        }
        int stepsTaken;
        int minimumSteps;

        try {
            stepsTaken = args.get("stepsTaken")
                    .getAsBigDecimal().intValueExact();
            minimumSteps = args.get("minimumSteps")
                    .getAsBigDecimal().intValueExact();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
            		"Step counts must be integers");
        }
        double score = WordLadderUtil.calculateScore(
                stepsTaken, minimumSteps);
        JsonObject result = new JsonObject();
        result.addProperty("stepsTaken", stepsTaken);
        result.addProperty("minimumSteps", minimumSteps);
        result.addProperty("score", score);
        result.addProperty("result", true);

        return result;
    }
    
    // Gets the next holiday for submissions
    private JsonObject getUpcomingTheme() throws SQLException {
        JsonObject result = new JsonObject();
        Integer themeId = puzzleDAO.findUpcomingThemeId();

        // Reject the request if no upcoming holiday exists
        if (themeId == null) {
            result.addProperty("result", false);
            result.addProperty("error",
                    "No upcoming holiday found");
            return result;
        }

        String themeName = puzzleDAO.findThemeName(themeId);
        if (themeName == null) {
            result.addProperty("result", false);
            result.addProperty("error",
                    "Holiday theme not found");
            return result;
        }
        result.addProperty("themeId", themeId);
        result.addProperty("themeName", themeName);
        result.addProperty("result", true);

        return result;
    }


    //Records and checks the holiday relevance decision.
    private JsonObject validateTheme(JsonObject args)
    		throws SQLException {
    	if (args == null
    			|| !args.has("start")
    			|| !args.has("goal")
    			|| !args.has("themeId")
    			|| !args.has("startRelevant")
    			|| !args.has("goalRelevant")
    			|| !args.has("reason")) {
    		throw new IllegalArgumentException(
    				"Missing theme validation information");
    	}
    	String start;
    	String goal;
    	String reason;

    	int themeId;
    	boolean startRelevant;
    	boolean goalRelevant;
    	try {
    		start = args.get("start").getAsString()
    				.trim().toUpperCase(java.util.Locale.ROOT);
    		goal = args.get("goal").getAsString()
    				.trim().toUpperCase(java.util.Locale.ROOT);
    		themeId = args.get("themeId")
    				.getAsBigDecimal().intValueExact();
    		// Make sure the values are booleans
		if (!args.get("startRelevant").isJsonPrimitive()
				|| !args.get("startRelevant")
					.getAsJsonPrimitive().isBoolean()
				|| !args.get("goalRelevant").isJsonPrimitive()
				|| !args.get("goalRelevant")
					.getAsJsonPrimitive().isBoolean()) {
		throw new IllegalArgumentException(
				"Invalid relevance values");
		}

		startRelevant =
				args.get("startRelevant").getAsBoolean();
		goalRelevant =
				args.get("goalRelevant").getAsBoolean();
		reason = args.get("reason").getAsString().trim();

    	} catch (RuntimeException e) {
    	throw new IllegalArgumentException(
    			"Invalid theme validation arguments");
    	}

    	// Both words must contain five letters
    	if (!start.matches("[A-Z]{5}")
    			|| !goal.matches("[A-Z]{5}")) {
    		throw new IllegalArgumentException(
    			"Words must contain exactly five letters");
    		}

    	if (reason.isEmpty() || reason.length() > 1000) {
    		throw new IllegalArgumentException(
    			"Invalid theme explanation");
    		}

    	// Verify the holiday against the database
    	Integer actualThemeId =
    			puzzleDAO.findUpcomingThemeId();
    	if (actualThemeId == null
    			|| actualThemeId != themeId) {
    	throw new IllegalArgumentException(
    			"Incorrect upcoming holiday");
    	}
    	String themeName =
    			puzzleDAO.findThemeName(themeId);
    	if (themeName == null) {
    		throw new IllegalArgumentException(
    				"Holiday theme not found");
    		}

    	// Both words must be relevant
    	boolean approved =
    			startRelevant && goalRelevant;
    	JsonObject result = new JsonObject();
    	result.addProperty("start", start);
    	result.addProperty("goal", goal);
    	result.addProperty("themeId", themeId);
    	result.addProperty("themeName", themeName);
    	
    	result.addProperty("startRelevant", startRelevant);
    	result.addProperty("goalRelevant", goalRelevant);
    	
    	result.addProperty("reason", reason);
    	result.addProperty("result", approved);

    	return result;
    }
 
    // Finds a validation for the same pair of words
    private JsonObject findValidation(
            JsonArray history, String toolName,
            String start, String goal) {
        for (JsonElement element : history) {
            JsonObject entry = element.getAsJsonObject();

            if (!toolName.equals(
                    entry.get("toolCalled").getAsString())) {
                continue;
            }
            if (!entry.get("success").getAsBoolean()) {
                continue;
            }
            JsonObject observation =
                    entry.getAsJsonObject("observation");
            if (!observation.has("start")
                    || !observation.has("goal")
                    || !observation.has("result")) {
                continue;
            }
            if (start.equals(
                        observation.get("start").getAsString())
                    && goal.equals(
                        observation.get("goal").getAsString())
                    && observation.get("result").getAsBoolean()) {
                return observation;
            }
        }
        return null;
    }

    // Saves a puzzle after all checks have passed
    public JsonObject addUserPuzzle(
            JsonObject args, int userId,
            JsonArray history, String submittedStart,
            String submittedGoal, boolean allowSave)
            throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid user");
        }
        if (!allowSave) {
            throw new IllegalArgumentException(
            		"Puzzle submission was not authorized");
        }
        if (args == null
                || !args.has("start")
                || !args.has("goal")
                || !args.get("start").isJsonPrimitive()
                || !args.get("goal").isJsonPrimitive()) {
            throw new IllegalArgumentException(
                    "Missing puzzle words");
        }
        
        String start = args.get("start").getAsString()
                .trim().toUpperCase(Locale.ROOT);
        String goal = args.get("goal").getAsString()
                .trim().toUpperCase(Locale.ROOT);

        if (!start.matches("[A-Z]{5}")
                || !goal.matches("[A-Z]{5}")
                || start.equals(goal)) {
            throw new IllegalArgumentException(
                    "Invalid puzzle words");
        }

        // Only save the words submitted by the user
        if (!start.equals(submittedStart)
                || !goal.equals(submittedGoal)) {
            throw new IllegalArgumentException(
                    "Words do not match the submitted puzzle");
        }

        // Check that every validation was completed
        String[] requiredTools = {
            "dictionaryCheck",
            "profanityCheck",
            "validateTheme",
            "puzzleVerify",
            "calculateSolution"
        };

        for (String tool : requiredTools) {
            if (findValidation(
                    history, tool, start, goal) == null) {
                throw new IllegalArgumentException(
                        "Missing successful validation: " + tool);
            }
        }

        // Get the theme
        JsonObject theme = findValidation(
                history, "validateTheme", start, goal);
        int themeId = theme.get("themeId").getAsInt();
        Integer actualThemeId =
                puzzleDAO.findUpcomingThemeId();

        if (actualThemeId == null
                || actualThemeId != themeId) {
            throw new IllegalArgumentException(
                    "Holiday theme is no longer valid");
        }

        // Make sure the holiday was retrieved 
        boolean themeRetrieved = false;
        for (JsonElement element : history) {
            JsonObject entry = element.getAsJsonObject();
            if ("getUpcomingTheme".equals(
                    entry.get("toolCalled").getAsString())
                    && entry.get("success").getAsBoolean()) {
                JsonObject observation =
                        entry.getAsJsonObject("observation");
                if (observation.get("themeId").getAsInt()
                        == themeId) {
                    themeRetrieved = true;
                }
            }
        }

        if (!themeRetrieved) {
            throw new IllegalArgumentException(
                    "Upcoming holiday was not retrieved");
        }

        // Recheck dictionary and profanity before inserting
        if (!wordDAO.isValidWord(start)
                || !wordDAO.isValidWord(goal)
                || wordDAO.isBlockedWord(start)
                || wordDAO.isBlockedWord(goal)) {
            throw new IllegalArgumentException(
                    "Puzzle words failed final validation");
        }

        // Find the shortest solution 
        int ladderLength =
                WordLadderUtil.getLadderLength(start, goal);
        if (ladderLength < 2) {
            throw new IllegalArgumentException(
                    "No valid word ladder exists");
        }
        int minimumSteps = ladderLength - 1;
        
        // Get the database IDs for both words
        Integer startId = puzzleDAO.findWordId(start);
        Integer goalId = puzzleDAO.findWordId(goal);

        if (startId == null || goalId == null) {
            throw new IllegalArgumentException(
                    "Puzzle words not found in database");
        }

        // Prevent duplicate puzzles
        if (puzzleDAO.puzzleExists(startId, goalId)) {
            throw new IllegalArgumentException(
                    "This puzzle already exists");
        }

        // Difficulty is based on the minimum steps
        int difficultyScore =
        		WordLadderUtil.calculateDifficulty(minimumSteps);
        Puzzle puzzle = new Puzzle(
                startId,
                goalId,
                themeId,
                userId,
                difficultyScore,
                ladderLength);

        // Insert the approved puzzle
        int puzzleId = puzzleDAO.insert(puzzle);
        JsonObject result = new JsonObject();

        result.addProperty("puzzleId", puzzleId);
        result.addProperty("start", start);
        result.addProperty("goal", goal);
        result.addProperty("themeId", themeId);
        result.addProperty("userId", userId);
        result.addProperty("difficultyScore", difficultyScore);
        result.addProperty("ladderLength", ladderLength);
        result.addProperty("minimumSteps", minimumSteps);
        result.addProperty("saved", true);
        result.addProperty("result", true);

        return result;
    }
}