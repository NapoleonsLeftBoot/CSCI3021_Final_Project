const startWord = "CROWN";
const goalWord = "DROPS";

const form = document.getElementById("ladder-form");
const answerRows = document.getElementById("answer-rows");
const submitButton = document.getElementById("submit-word");
const message = document.getElementById("game-message");
const attemptCounter = document.getElementById("attempt-counter");
const resetButton = document.getElementById("reset-game");

//for adding the puzzle
const addPuzzleButton = document.getElementById("add-puzzle");
const addPuzzleContainer = document.getElementById("add-puzzle-container");
const addPuzzleForm = document.getElementById("add-puzzle-form");
const cancelPuzzleButton = document.getElementById("cancel-puzzle");
const addPuzzleMessage = document.getElementById("add-puzzle-message");

let currentRow = 0;
let attempts = 0;
let gameComplete = false;


// Get the word entered in a row.
function getRowWord(row) {
    const inputs = row.querySelectorAll("input");

    return Array.from(inputs)
        .map(input => input.value.toUpperCase())
        .join("");
}


// Check whether all five boxes have a letter.
function isRowComplete(row) {
    const inputs = row.querySelectorAll("input");

    return Array.from(inputs).every(input => input.value !== "");
}


// Check whether exactly one letter is different.
function changesOneLetter(word1, word2) {
    if (word1.length !== 5 || word2.length !== 5) {
        return false;
    }

    let differences = 0;

    for (let i = 0; i < 5; i++) {
        if (word1[i] !== word2[i]) {
            differences++;
        }
    }

    return differences === 1;
}


// Show a message under the puzzle.
function showMessage(text, type = "") {
    message.textContent = text;
    message.className = "game-message";

    if (type !== "") {
        message.classList.add(type);
    }
}


// Update the number of attempts.
function updateAttempts() {
    attemptCounter.textContent = "Attempts: " + attempts;
}


// Add a new row with five letter boxes.
function createAnswerRow() {
    const row = document.createElement("div");
    row.className = "word-row answer-row";
    row.dataset.row = currentRow;

    for (let i = 0; i < 5; i++) {
        const input = document.createElement("input");

        input.type = "text";
        input.maxLength = 1;
        input.setAttribute("aria-label", "Word " + (currentRow + 1) + ", letter " + (i + 1));

        // Only allow one letter in each box.
        input.addEventListener("input", function() {
            input.value = input.value.replace(/[^a-zA-Z]/g, "").toUpperCase().slice(0, 1);
            row.classList.remove("incorrect");

            if (input.value && i < 4) {
                row.querySelectorAll("input")[i + 1].focus();
            }
        });

        // Backspace moves to the previous box.
        input.addEventListener("keydown", function(event) {
            if (event.key === "Backspace" && input.value === "" && i > 0) {
                row.querySelectorAll("input")[i - 1].focus();
            }

            if (event.key === "Enter") {
                event.preventDefault();
                form.requestSubmit();
            }
        });

        row.appendChild(input);
    }

    answerRows.appendChild(row);
    row.querySelector("input").focus();
}


// Check a submitted word.
form.addEventListener("submit", function(event) {
    event.preventDefault();

    if (gameComplete) {
        return;
    }

    const row = answerRows.children[currentRow];
    const word = getRowWord(row);

    if (!isRowComplete(row)) {
        showMessage("Please fill in all five letters.", "error");
        return;
    }

    attempts++;
    updateAttempts();

    let previousWord = startWord;

    if (currentRow > 0) {
        previousWord = getRowWord(answerRows.children[currentRow - 1]);
    }

    if (!changesOneLetter(previousWord, word)) {
        row.classList.add("incorrect");
        showMessage("You must change exactly one letter from the previous word.", "error");
        return;
    }

    // This row is correct, so lock it.
    row.classList.remove("incorrect");
    row.classList.add("correct");

    row.querySelectorAll("input").forEach(function(input) {
        input.disabled = true;
    });

    // Check if the destination word has been reached.
    if (word === goalWord) {
        gameComplete = true;
        showMessage("You win! You completed today's word ladder.", "success");
        submitButton.disabled = true;
        submitButton.textContent = "Puzzle Complete";
        return;
    }

    // Make another row for the next guess.
    currentRow++;
    createAnswerRow();

    showMessage("Correct! Enter the next word.");
});


// Reset the puzzle.
resetButton.addEventListener("click", function() {
    currentRow = 0;
    attempts = 0;
    gameComplete = false;

    answerRows.innerHTML = "";

    submitButton.disabled = false;
    submitButton.textContent = "Submit Word";

    updateAttempts();
    showMessage("Enter your first word to begin!");

    createAnswerRow();
});


// Start with one empty answer row.
createAnswerRow();

// Open the Add Puzzle popup.
addPuzzleButton.addEventListener("click", function() {
    addPuzzleContainer.hidden = false;
    addPuzzleMessage.textContent = "";
});

// Close the popup.
cancelPuzzleButton.addEventListener("click", function() {
    addPuzzleContainer.hidden = true;
});

// Additional elements for the AI puzzle submission.
const puzzleStartInput =
    document.getElementById("puzzle-start");

const puzzleGoalInput =
    document.getElementById("puzzle-goal");

const puzzleTheme =
    document.getElementById("puzzle-theme");

const submitPuzzleButton =
    document.getElementById("submit-puzzle");

const agentLoading =
    document.getElementById("agent-loading");

const agentResults =
    document.getElementById("agent-results");

const agentChecks =
    document.getElementById("agent-checks");

const puzzleDetails =
    document.getElementById("puzzle-details");

let agentRunning = false;


// Automatically capitalize the puzzle words.
puzzleStartInput.addEventListener("input", function() {

    this.value = this.value
        .replace(/[^a-zA-Z]/g, "")
        .toUpperCase();

});

puzzleGoalInput.addEventListener("input", function() {

    this.value = this.value
        .replace(/[^a-zA-Z]/g, "")
        .toUpperCase();

});


// Clears the previous submission results.
function clearAgentResults() {

    addPuzzleMessage.textContent = "";

    agentResults.hidden = true;

    puzzleDetails.hidden = true;

    agentChecks.textContent = "";
}


// Retrieves the next holiday from the backend.
async function loadUpcomingHoliday() {

    puzzleTheme.textContent = "Loading...";

    try {

        const result =
            await HoliDailyAgent.getUpcomingTheme();

        const theme =
            HoliDailyAgent.getToolResult(
                result, "getUpcomingTheme");

        if (theme && theme.result === true) {

            puzzleTheme.textContent = theme.themeName;

        } else {

            puzzleTheme.textContent = "Unavailable";

        }

    } catch (error) {

        puzzleTheme.textContent = "Unavailable";

        addPuzzleMessage.textContent = error.message;

        addPuzzleMessage.style.color = "#b34b4b";
    }
}


// Open the Add Puzzle popup.
addPuzzleButton.addEventListener("click", function() {

    addPuzzleContainer.hidden = false;

    clearAgentResults();

    loadUpcomingHoliday();

    puzzleStartInput.focus();

});


// Close the popup.
cancelPuzzleButton.addEventListener("click", function() {

    if (!agentRunning) {

        addPuzzleContainer.hidden = true;

    }
});


// Close the popup when clicking outside the form.
addPuzzleContainer.addEventListener("click", function(event) {

    if (event.target === addPuzzleContainer
            && !agentRunning) {

        addPuzzleContainer.hidden = true;

    }
});


// Converts internal tool names into readable labels.
function getToolLabel(toolName) {

    switch (toolName) {

        case "dictionaryCheck":
            return "Dictionary validation";

        case "profanityCheck":
            return "Profanity validation";

        case "getUpcomingTheme":
            return "Upcoming holiday retrieval";

        case "validateTheme":
            return "Holiday relevance";

        case "puzzleVerify":
            return "Puzzle solvability";

        case "calculateSolution":
            return "Shortest solution calculation";

        case "addUserPuzzle":
            return "Database submission";

        default:
            return toolName;
    }
}


// Displays the results of the agent's tool calls.
function displayAgentResults(result) {

    agentChecks.textContent = "";

    if (!result.toolCalls
            || result.toolCalls.length === 0) {

        return;
    }

    agentResults.hidden = false;

    for (const call of result.toolCalls) {

        const item = document.createElement("li");

        const passed = call.success === true;

        item.textContent =
            (passed ? "PASS: " : "FAIL: ")
            + getToolLabel(call.toolCalled);

        item.className =
            passed ? "agent-pass" : "agent-fail";

        agentChecks.appendChild(item);

        // Display the AI's holiday explanation.
        if (call.toolCalled === "validateTheme"
                && call.observation.reason) {

            const explanation =
                document.createElement("li");

            explanation.textContent =
                call.observation.reason;

            explanation.className =
                "agent-explanation";

            agentChecks.appendChild(explanation);
        }
    }
}


// Displays information about a successfully saved puzzle.
function displayPuzzleDetails(result) {

    const puzzle =
        HoliDailyAgent.getToolResult(
            result, "addUserPuzzle");

    if (!puzzle || puzzle.saved !== true) {

        return;
    }

    document.getElementById(
        "puzzle-difficulty").textContent =
            puzzle.difficultyScore + "/100";

    document.getElementById(
        "puzzle-minimum-steps").textContent =
            puzzle.minimumSteps;

    document.getElementById(
        "puzzle-ladder-length").textContent =
            puzzle.ladderLength;

    puzzleDetails.hidden = false;
}


// Submit a new puzzle through the AI agent.
addPuzzleForm.addEventListener("submit",
        async function(event) {

    event.preventDefault();

    // Prevent multiple submissions.
    if (agentRunning) {

        return;
    }

    const start =
        puzzleStartInput.value.trim().toUpperCase();

    const end =
        puzzleGoalInput.value.trim().toUpperCase();

    clearAgentResults();

    // Perform basic input validation.
    try {

        HoliDailyAgent.checkWords(start, end);

    } catch (error) {

        addPuzzleMessage.textContent = error.message;

        addPuzzleMessage.style.color = "#b34b4b";

        return;
    }

    agentRunning = true;

    submitPuzzleButton.disabled = true;

    cancelPuzzleButton.disabled = true;

    puzzleStartInput.disabled = true;

    puzzleGoalInput.disabled = true;

    submitPuzzleButton.textContent = "Validating...";

    agentLoading.hidden = false;

    try {

        const result =
            await HoliDailyAgent.submitPuzzle(start, end);

        // Display the completed validation checks.
        displayAgentResults(result);

        // Update the holiday using the actual submission result.
        const theme =
            HoliDailyAgent.getToolResult(
                result, "getUpcomingTheme");

        if (theme && theme.result === true) {

            puzzleTheme.textContent = theme.themeName;

        }

        // Only report success if the puzzle was saved.
        if (result.puzzleSaved === true) {

            addPuzzleMessage.textContent =
                result.success
                    ? "Puzzle added successfully!"
                    : result.message
                        || "Puzzle saved with a server warning.";

            addPuzzleMessage.style.color =
                result.success ? "#38866a" : "#9a6700";

            displayPuzzleDetails(result);

        } else {

            addPuzzleMessage.textContent =
                HoliDailyAgent.getErrorMessage(result);

            addPuzzleMessage.style.color = "#b34b4b";

        }

    } catch (error) {

        console.error("AI Puzzle Error:", error);

        addPuzzleMessage.textContent = error.message;

        addPuzzleMessage.style.color = "#b34b4b";

    } finally {

        agentRunning = false;

        agentLoading.hidden = true;

        submitPuzzleButton.disabled = false;

        cancelPuzzleButton.disabled = false;

        puzzleStartInput.disabled = false;

        puzzleGoalInput.disabled = false;

        submitPuzzleButton.textContent =
            "Validate and Save Puzzle";

    }
});

console.log("Puzzle.js loaded!");