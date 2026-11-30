package com.mycompany.holidaily.agent;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

// Defines the operations required by the agent loop.
// Each AI provider handles its own conversation format.
public interface AgentClient {

    JsonArray startConversation(String goal);

    JsonObject requestNextAction(JsonArray conversation)
            throws IOException;

    JsonArray getToolCalls(JsonObject modelResponse);

    String getMessage(JsonObject modelResponse);

    void addObservations(
            JsonArray conversation,
            JsonArray observations);
}