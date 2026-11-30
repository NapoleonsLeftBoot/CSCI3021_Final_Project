// Handles communication between the frontend and the AI agent.

const HoliDailyAgent = {

    // Sends a request to the agent servlet.
    async request(data) {

        const response = await fetch("api/agent", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            credentials: "same-origin",

            body: JSON.stringify(data)
        });

        let result;

        try {

            result = await response.json();

        } catch (error) {

            throw new Error(
                "The server returned an invalid response."
            );
        }

        if (response.status === 401) {

            throw new Error(
                "You must log in before using the agent."
            );
        }

        if (!response.ok) {

            throw new Error(
                result.error
                || result.message
                || "The agent request failed."
            );
        }

        return result;
    },

    // Validates a puzzle without saving it.
    async validatePuzzle(start, end) {

        start = this.cleanWord(start);
        end = this.cleanWord(end);

        this.checkWords(start, end);

        return this.request({

            goal: "Fully validate a word ladder puzzle from "
                + start + " to " + end
                + ". Check dictionary, profanity, "
                + "holiday relevance, solvability, "
                + "and minimum solution steps.",

            submitPuzzle: false
        });
    },

    // Validates and saves a puzzle.
    async submitPuzzle(start, end) {

        start = this.cleanWord(start);
        end = this.cleanWord(end);

        this.checkWords(start, end);

        return this.request({

            goal: "Validate and submit a puzzle.",

            submitPuzzle: true,

            start: start,

            end: end
        });
    },

    // Retrieves the upcoming holiday.
    async getUpcomingTheme() {

        return this.request({

            goal: "Retrieve the next upcoming holiday theme.",

            submitPuzzle: false
        });
    },

    // Sends a general request to the agent.
    async askAgent(goal) {

        return this.request({

            goal: goal,

            submitPuzzle: false
        });
    },

    // Finds a specific tool result.
    getToolResult(result, toolName) {

        if (!result.toolCalls) {

            return null;
        }

        for (const call of result.toolCalls) {

            if (call.toolCalled === toolName) {

                return call.observation;
            }
        }

        return null;
    },

    // Returns a readable error message.
    getErrorMessage(result) {

        if (result.toolCalls) {

            for (const call of result.toolCalls) {

                if (!call.success) {

                    const observation = call.observation;

                    if (observation.error) {

                        return observation.error;
                    }

                    switch (call.toolCalled) {

                        case "dictionaryCheck":
                            return "Both words must be "
                                + "in the dictionary.";

                        case "profanityCheck":
                            return "One or both words "
                                + "are not allowed.";

                        case "validateTheme":
                            return observation.reason
                                || "The words do not fit "
                                + "the upcoming holiday.";

                        case "puzzleVerify":
                            return "No valid word ladder "
                                + "exists between these words.";

                        case "calculateSolution":
                            return "A solution could not "
                                + "be calculated.";

                        default:
                            return "Puzzle validation failed.";
                    }
                }
            }
        }

        return result.error
            || result.message
            || "The request could not be completed.";
    },

    // Standardizes a submitted word.
    cleanWord(word) {

        return String(word || "")
            .trim()
            .toUpperCase();
    },

    // Performs basic frontend input validation.
    checkWords(start, end) {

        if (!/^[A-Z]{5}$/.test(start)
                || !/^[A-Z]{5}$/.test(end)) {

            throw new Error(
                "Both words must contain exactly five letters."
            );
        }

        if (start === end) {

            throw new Error(
                "The starting and ending words must be different."
            );
        }
    }
};