package com.mycompany.holidaily.agent;

import com.google.gson.*;

// Contains the tool definitions used by the AI agent.
public class AgentTools {

    public static JsonArray getDefinitions() {

        JsonArray declarations = new JsonArray();

        declarations.add(createTool(
                "dictionaryCheck",
                "Check if both words exist in the dictionary."));

        declarations.add(createTool(
                "profanityCheck",
                "Check if either word is blocked."));

        declarations.add(createTool(
                "puzzleVerify",
                "Check if a word ladder is possible."));

        declarations.add(createTool(
                "calculateSolution",
                "Calculate the shortest ladder length "
                + "and minimum number of steps."));

        declarations.add(createScoreTool());
        declarations.add(createThemeTool());
        declarations.add(createThemeValidationTool());

        declarations.add(createTool(
                "addUserPuzzle",
                "Save a user-submitted puzzle after all required "
                + "validation checks have passed."));

        return declarations;
    }
    // Creates a tool definition 
    private static JsonObject createTool(
            String name, String description) {
        JsonObject tool = new JsonObject();

        tool.addProperty("name", name);
        tool.addProperty("description", description);

        JsonObject parameters = new JsonObject();
        parameters.addProperty("type", "OBJECT");

        JsonObject properties = new JsonObject();

        JsonObject start = new JsonObject();
        start.addProperty("type", "STRING");
        start.addProperty("description",
                "The first five-letter word");

        JsonObject goal = new JsonObject();
        goal.addProperty("type", "STRING");
        goal.addProperty("description",
                "The second five-letter word");

        properties.add("start", start);
        properties.add("goal", goal);

        parameters.add("properties", properties);

        JsonArray required = new JsonArray();

        required.add("start");
        required.add("goal");

        parameters.add("required", required);

        tool.add("parameters", parameters);

        return tool;
    }
    
    // Defines the scoring tool 
    private static JsonObject createScoreTool() {
         JsonObject tool = new JsonObject();

         tool.addProperty("name", "calculateScore");
         tool.addProperty("description",
                 "Calculate a player's score using "
                 + "steps taken and minimum steps.");

         JsonObject parameters = new JsonObject();
         parameters.addProperty("type", "OBJECT");

         JsonObject properties = new JsonObject();

         JsonObject stepsTaken = new JsonObject();
         stepsTaken.addProperty("type", "INTEGER");

         JsonObject minimumSteps = new JsonObject();
         minimumSteps.addProperty("type", "INTEGER");

         properties.add("stepsTaken", stepsTaken);
         properties.add("minimumSteps", minimumSteps);

         parameters.add("properties", properties);

         JsonArray required = new JsonArray();

         required.add("stepsTaken");
         required.add("minimumSteps");

         parameters.add("required", required);

         tool.add("parameters", parameters);

         return tool;
     }
    
 // Defines the upcoming holiday tool 
    private static JsonObject createThemeTool() {
        JsonObject tool = new JsonObject();
        tool.addProperty("name", "getUpcomingTheme");
        tool.addProperty("description",
                "Gets the next upcoming holiday theme "
                + "from the database.");

        JsonObject parameters = new JsonObject();

        parameters.addProperty("type", "OBJECT");
        parameters.add("properties", new JsonObject());

        tool.add("parameters", parameters);

        return tool;
    }
    
 // Defines the holiday relevance tool
    private static JsonObject createThemeValidationTool() {
        JsonObject tool = new JsonObject();

        tool.addProperty("name", "validateTheme");

        tool.addProperty("description",
                "Records whether both words are relevant "
                + "to the upcoming holiday. Only call this "
                + "after retrieving the upcoming theme.");

        JsonObject parameters = new JsonObject();
        parameters.addProperty("type", "OBJECT");

        JsonObject properties = new JsonObject();

        JsonObject start = new JsonObject();
        start.addProperty("type", "STRING");

        JsonObject goal = new JsonObject();
        goal.addProperty("type", "STRING");

        JsonObject themeId = new JsonObject();
        themeId.addProperty("type", "INTEGER");

        JsonObject startRelevant = new JsonObject();
        startRelevant.addProperty("type", "BOOLEAN");

        JsonObject goalRelevant = new JsonObject();
        goalRelevant.addProperty("type", "BOOLEAN");

        JsonObject reason = new JsonObject();
        reason.addProperty("type", "STRING");

        properties.add("start", start);
        properties.add("goal", goal);
        properties.add("themeId", themeId);
        properties.add("startRelevant", startRelevant);
        properties.add("goalRelevant", goalRelevant);
        properties.add("reason", reason);

        parameters.add("properties", properties);

        JsonArray required = new JsonArray();

        required.add("start");
        required.add("goal");
        required.add("themeId");
        required.add("startRelevant");
        required.add("goalRelevant");
        required.add("reason");

        parameters.add("required", required);

        tool.add("parameters", parameters);

        return tool;
    }
}