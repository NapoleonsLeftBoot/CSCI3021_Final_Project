let startWord = "";
let goalWord = "";

let currentPuzzle = null;
let puzzleLoaded = false;

const form = document.getElementById("ladder-form");
const answerRows = document.getElementById("answer-rows");
const submitButton = document.getElementById("submit-word");
const message = document.getElementById("game-message");
const attemptCounter = document.getElementById("attempt-counter");
const resetButton = document.getElementById("reset-game");

// For adding a puzzle
const addPuzzleButton = document.getElementById("add-puzzle");
const addPuzzleContainer = document.getElementById("add-puzzle-container");
const addPuzzleForm = document.getElementById("add-puzzle-form");
const cancelPuzzleButton = document.getElementById("cancel-puzzle");
const addPuzzleMessage = document.getElementById("add-puzzle-message");

// For the holiday calendar
const calendarDate = document.getElementById("calendar-date");
const calendarMonth = document.getElementById("calendar-month");
const holidayNames = document.getElementById("holiday-names");
const holidayDate = document.getElementById("holiday-date");

let currentRow = 0;
let attempts = 0;
let gameComplete = false;

// Load daily puzzle
// Retrieve today's puzzle from the database.
async function loadDailyPuzzle() {
    puzzleLoaded = false;
    submitButton.disabled = true;
    resetButton.disabled = true;
    showMessage("Loading today's puzzle...");
    try {

        const response = await fetch("api/daily-puzzle", {
            method: "GET",
            cache: "no-store"
        });

        const result = await response.json();
        if (!response.ok || !result.success || !result.puzzle) {
            throw new Error(
                result.error || "Unable to load daily puzzle."
            );
        }
        currentPuzzle = result.puzzle;
        startWord = currentPuzzle.start.toUpperCase();
        goalWord = currentPuzzle.goal.toUpperCase();

        // Make sure both words are valid 
        if (!/^[A-Z]{5}$/.test(startWord)
                || !/^[A-Z]{5}$/.test(goalWord)
                || startWord === goalWord) {
            throw new Error("Invalid puzzle received.");
        }

        // Get the starting and ending letter boxes
        const startBoxes =
            document.querySelectorAll(".start-letter");
        const goalBoxes =
            document.querySelectorAll(".goal-letter");

        // Show the puzzle words
        for (let i = 0; i < 5; i++) {
            startBoxes[i].textContent = startWord[i];
            goalBoxes[i].textContent = goalWord[i];
        }

        // Update accessibility labels
        document.getElementById("start-word-row")
            .setAttribute(
                "aria-label",
                "Starting word: " + startWord
            );
        document.getElementById("goal-word-row")
            .setAttribute(
                "aria-label",
                "Destination word: " + goalWord
            );

        // Initialize the game
        currentRow = 0;
        attempts = 0;
        gameComplete = false;
        answerRows.innerHTML = "";

        updateAttempts();
        createAnswerRow();

        puzzleLoaded = true;
        submitButton.disabled = false;
        resetButton.disabled = false;
        submitButton.textContent = "Submit Word";

        showMessage("Enter your first word to begin!");
        console.log("Daily puzzle loaded:", currentPuzzle);
    } catch (error) {
        console.error("Daily puzzle loading error:", error);
        showMessage(error.message, "error");
    }
}

// Load today's holiday from the database.
async function loadHolidays() {

    // Check that the calendar elements exist.
    if (!calendarDate || !calendarMonth || !holidayNames || !holidayDate) {
        console.error("Holiday calendar elements are missing from index.html.");
        return;
    }

    // Get the current local date.
    const today = new Date();

    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, "0");
    const day = String(today.getDate()).padStart(2, "0");

    const formattedDate = `${year}-${month}-${day}`;

    // Update the calendar icon.
    calendarDate.textContent = day;

    calendarMonth.textContent = today.toLocaleString(
        "en-US",
        { month: "short" }
    ).toUpperCase();

    // Display the full current date.
    holidayDate.textContent = today.toLocaleDateString(
        "en-US",
        {
            year: "numeric",
            month: "long",
            day: "numeric"
        }
    );

    try {

        // Request today's holidays from HolidayServlet.
        const response = await fetch(
            `api/holliday?date=${formattedDate}`
        );

        if (!response.ok) {
            throw new Error(`HTTP error: ${response.status}`);
        }

        const result = await response.json();

        console.log("Today's holiday response:", result);

        if (
            result.success &&
            Array.isArray(result.themes) &&
            result.themes.length > 0
        ) {

            // Display all holidays returned by the database.
            const names = result.themes.map(theme => theme.name);

            holidayNames.textContent = names.join(", ");

        } else {

            holidayNames.textContent = "No Holiday Available";

        }

    } catch (error) {

        console.error("Holiday Loading Error:", error);

        holidayNames.textContent = "Unable to Load Holiday";

    }
}


/* =========================================================
   WORD LADDER HELPER FUNCTIONS
========================================================= */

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
    if (!message) {
        return;
    }

    message.textContent = text;
    message.className = "game-message";

    if (type !== "") {
        message.classList.add(type);
    }
}


// Update the number of attempts.
function updateAttempts() {
    if (attemptCounter) {
        attemptCounter.textContent = "Attempts: " + attempts;
    }
}


/* =========================================================
   CREATE ANSWER ROWS
========================================================= */

// Add a new row with five letter boxes.
function createAnswerRow() {

    const row = document.createElement("div");
    row.className = "word-row answer-row";
    row.dataset.row = currentRow;

    for (let i = 0; i < 5; i++) {

        const input = document.createElement("input");

        input.type = "text";
        input.maxLength = 1;

        input.setAttribute(
            "aria-label",
            "Word " + (currentRow + 1) + ", letter " + (i + 1)
        );

        // Only allow one letter in each box.
        input.addEventListener("input", function() {

            input.value = input.value
                .replace(/[^a-zA-Z]/g, "")
                .toUpperCase()
                .slice(0, 1);

            row.classList.remove("incorrect");

            if (input.value && i < 4) {
                row.querySelectorAll("input")[i + 1].focus();
            }
        });

        // Backspace moves to the previous box.
        input.addEventListener("keydown", function(event) {

            if (
                event.key === "Backspace" &&
                input.value === "" &&
                i > 0
            ) {
                row.querySelectorAll("input")[i - 1].focus();
            }

            if (event.key === "Enter") {
                event.preventDefault();

                if (form) {
                    form.requestSubmit();
                }
            }
        });

        row.appendChild(input);
    }

    answerRows.appendChild(row);

    row.querySelector("input").focus();
}


/* =========================================================
   SUBMIT WORD
========================================================= */

if (form && answerRows && submitButton) {
    form.addEventListener("submit", function(event) {
        event.preventDefault();
		if (!puzzleLoaded || gameComplete) {
		    return;
		}
        const row = answerRows.children[currentRow];
        if (!row) {
            return;
        }
        const word = getRowWord(row);
        if (!isRowComplete(row)) {
            showMessage("Please fill in all five letters.", "error");
            return;
        }

        attempts++;
        updateAttempts();
        let previousWord = startWord;
        if (currentRow > 0) {
            previousWord = getRowWord(
                answerRows.children[currentRow - 1]
            );
        }
        if (!changesOneLetter(previousWord, word)) {
            row.classList.add("incorrect");
            showMessage(
                "You must change exactly one letter from the previous word.",
                "error"
            );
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

            showMessage(
                "You win! You completed today's word ladder.",
                "success"
            );

            submitButton.disabled = true;
            submitButton.textContent = "Puzzle Complete";

            return;
        }

        // Make another row for the next guess.
        currentRow++;

        createAnswerRow();

        showMessage("Correct! Enter the next word.");
    });
}

/* =========================================================
   RESET PUZZLE
========================================================= */

if (resetButton && answerRows) {

    resetButton.addEventListener("click", function() {

        // Do not reset until the puzzle has loaded.
        if (!puzzleLoaded) {
            return;
        }

        currentRow = 0;
        attempts = 0;
        gameComplete = false;

        answerRows.innerHTML = "";

        if (submitButton) {
            submitButton.disabled = false;
            submitButton.textContent = "Submit Word";
        }

        updateAttempts();

        showMessage("Enter your first word to begin!");

        createAnswerRow();
    });
}

/* =========================================================
   USER AUTHENTICATION
========================================================= */

const loginRequiredContainer =
    document.getElementById("login-required-container");

const loginRequiredCancel =
    document.getElementById("login-required-cancel");

const loginRequiredMessage =
    document.getElementById("login-required-message");

const loginRequiredTitle =
    document.getElementById("login-required-title");

const loginRequiredLink =
    document.getElementById("login-required-link");


// Check whether the user has an active session
async function checkLoginStatus() {

    const response = await fetch("api/session", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store"
    });

    if (!response.ok) {
        throw new Error("Unable to verify login status.");
    }

    const result = await response.json();

    return result.authenticated === true;
}


// Display authentication popup
function showLoginRequired(
    title = "Login Required",
    message = "You need to log in before adding a puzzle.",
    showLogin = true
) {

    loginRequiredTitle.textContent = title;
    loginRequiredMessage.textContent = message;

    loginRequiredLink.hidden = !showLogin;

    loginRequiredContainer.hidden = false;

    loginRequiredCancel.focus();
}


// Close authentication popup
function closeLoginRequired() {

    loginRequiredContainer.hidden = true;

    addPuzzleButton.focus();
}


// Cancel button
if (loginRequiredCancel) {
    loginRequiredCancel.addEventListener(
        "click", closeLoginRequired
    );
}

/* =========================================================
   ADD PUZZLE POPUP
========================================================= */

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
	
const closePuzzleButton =
    document.getElementById("close-puzzle");

let agentRunning = false;


// Only allow uppercase letters in puzzle inputs.
[puzzleStartInput, puzzleGoalInput].forEach(input => {

    input.addEventListener("input", function() {

        input.value = input.value
            .replace(/[^a-zA-Z]/g, "")
            .toUpperCase()
            .slice(0, 5);
    });
});


// Clear results from the previous submission.
function clearAgentResults() {
    addPuzzleMessage.textContent = "";
    agentChecks.textContent = "";

    agentResults.hidden = true;
    puzzleDetails.hidden = true;
    closePuzzleButton.hidden = true;
}


// Retrieve the upcoming holiday using the AI agent.
async function loadUpcomingHoliday() {

    puzzleTheme.textContent = "Loading...";

    try {

        const result =
            await HoliDailyAgent.getUpcomingTheme();

        const theme = HoliDailyAgent.getToolResult(
            result,
            "getUpcomingTheme"
        );

        if (theme && theme.result) {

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
addPuzzleButton.addEventListener("click", async function() {
    try {
        const authenticated = await checkLoginStatus();
        if (!authenticated) {
            showLoginRequired();
            return;
        }

        addPuzzleContainer.hidden = false;
        clearAgentResults();
        loadUpcomingHoliday();
        puzzleStartInput.focus();

    } catch (error) {
        showLoginRequired(
            "Unable to Verify Login",
            error.message,
            false
        );
    }
});


// Close the popup.
cancelPuzzleButton.addEventListener("click", function() {

    if (!agentRunning) {

        addPuzzleContainer.hidden = true;
    }
});

// Close the popup after a successful submission.
closePuzzleButton.addEventListener("click", function() {

    if (!agentRunning) {

        addPuzzleContainer.hidden = true;

        addPuzzleForm.reset();

        clearAgentResults();
    }
})

// Close the popup when clicking outside the form.
addPuzzleContainer.addEventListener("click", function(event) {

    if (event.target === addPuzzleContainer
            && !agentRunning) {

        addPuzzleContainer.hidden = true;
    }
});


// Convert tool names into readable labels.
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

        case "calculateScore":
            return "Score calculation";

        default:
            return toolName;
    }
}


// Display each tool call and its result.
function displayAgentResults(result) {

    agentChecks.textContent = "";

    if (!result.toolCalls
            || result.toolCalls.length === 0) {

        agentResults.hidden = true;
        return;
    }

    agentResults.hidden = false;

    for (const call of result.toolCalls) {

        const item = document.createElement("li");

        item.textContent =
            (call.success ? "PASS: " : "FAIL: ")
            + getToolLabel(call.toolCalled);

        item.className =
            call.success ? "agent-pass" : "agent-fail";

        agentChecks.appendChild(item);

        // Display the agent's holiday explanation.
        if (call.toolCalled === "validateTheme"
                && call.observation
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


// Display the calculated puzzle details.
function displayPuzzleDetails(result) {

    const savedPuzzle = HoliDailyAgent.getToolResult(
        result,
        "addUserPuzzle"
    );

    if (!savedPuzzle || !savedPuzzle.saved) {

        puzzleDetails.hidden = true;
        return;
    }

    document.getElementById("puzzle-difficulty")
        .textContent = savedPuzzle.difficultyScore + "/100";

    document.getElementById("puzzle-minimum-steps")
        .textContent = savedPuzzle.minimumSteps;

    document.getElementById("puzzle-ladder-length")
        .textContent = savedPuzzle.ladderLength;

    puzzleDetails.hidden = false;
}


// Validate and submit a puzzle through the AI agent.
addPuzzleForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    if (agentRunning) {

        return;
    }

    const start = HoliDailyAgent.cleanWord(
        puzzleStartInput.value
    );

    const end = HoliDailyAgent.cleanWord(
        puzzleGoalInput.value
    );

    clearAgentResults();

    // Check the words before contacting the agent.
    try {

        HoliDailyAgent.checkWords(start, end);

    } catch (error) {

        addPuzzleMessage.textContent = error.message;
        addPuzzleMessage.style.color = "#b34b4b";

        return;
    }

    // Prevent multiple submissions while the agent runs.
    agentRunning = true;

    submitPuzzleButton.disabled = true;
    cancelPuzzleButton.disabled = true;
    puzzleStartInput.disabled = true;
    puzzleGoalInput.disabled = true;

    submitPuzzleButton.textContent = "Validating...";

    agentLoading.hidden = false;

    try {

        // Submit through the AI agent, not the old servlet.
        const result =
            await HoliDailyAgent.submitPuzzle(start, end);

        displayAgentResults(result);

        const theme = HoliDailyAgent.getToolResult(
            result,
            "getUpcomingTheme"
        );

        if (theme && theme.themeName) {

            puzzleTheme.textContent = theme.themeName;
        }

        // Only report a successful save if the database
        // insertion actually occurred.
        if (result.puzzleSaved === true) {

            addPuzzleMessage.textContent =
                result.success
                    ? "Puzzle added successfully!"
                    : result.message
                        || "Puzzle saved with a warning.";

            addPuzzleMessage.style.color =
                result.success ? "#38866a" : "#b34b4b";

            displayPuzzleDetails(result);
			closePuzzleButton.hidden = false;
        } else {

            addPuzzleMessage.textContent =
                HoliDailyAgent.getErrorMessage(result);

            addPuzzleMessage.style.color = "#b34b4b";
        }

    } catch (error) {

        console.error("Agent submission error:", error);

        addPuzzleMessage.textContent = error.message;
        addPuzzleMessage.style.color = "#b34b4b";

    } finally {

        agentRunning = false;

        submitPuzzleButton.disabled = false;
        cancelPuzzleButton.disabled = false;
        puzzleStartInput.disabled = false;
        puzzleGoalInput.disabled = false;

        submitPuzzleButton.textContent =
            "Validate and Save Puzzle";

        agentLoading.hidden = true;
    }
});


/* Initialze page= */

console.log("Puzzle.js loaded!");

console.log("Add Puzzle button:", addPuzzleButton);
console.log("Popup container:", addPuzzleContainer);

// Load today's puzzle from the database.
loadDailyPuzzle();

// Load today's holiday from the database.
loadHolidays();