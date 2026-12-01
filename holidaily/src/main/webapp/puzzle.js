const startWord = "CROWN";
const goalWord = "DROPS";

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

        if (gameComplete) {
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
loginRequiredCancel.addEventListener("click", closeLoginRequired);



/* =========================================================
   ADD PUZZLE POPUP
========================================================= */

// Open the Add Puzzle popup.
if (addPuzzleButton && addPuzzleContainer) {

    addPuzzleButton.addEventListener("click", function() {

        addPuzzleContainer.hidden = false;

        if (addPuzzleMessage) {
            addPuzzleMessage.textContent = "";
        }
    });
} 

// Close the popup.
if (cancelPuzzleButton && addPuzzleContainer) {

    cancelPuzzleButton.addEventListener("click", function() {
        addPuzzleContainer.hidden = true;
    });
}


// Close popup when clicking outside the form.
if (addPuzzleContainer) {

    addPuzzleContainer.addEventListener("click", function(event) {

        if (event.target === addPuzzleContainer) {
            addPuzzleContainer.hidden = true;
        }
    });
}


// Submit a new puzzle to the backend.
if (addPuzzleForm) {

    addPuzzleForm.addEventListener("submit", async function(event) {

        event.preventDefault();

        if (addPuzzleMessage) {
            addPuzzleMessage.textContent = "Submitting puzzle...";
            addPuzzleMessage.style.color = "#333";
        }

        const formData = new FormData(addPuzzleForm);

        try {

            const response = await fetch(
                new URL("api/tools/addpuzzle", document.baseURI),
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/x-www-form-urlencoded"
                    },
                    body: new URLSearchParams(formData)
                }
            );

            const result = await response.json();

            if (response.ok && result.success) {

                addPuzzleMessage.textContent =
                    "Puzzle added successfully!";

                addPuzzleMessage.style.color = "#38866a";

            } else {

                addPuzzleMessage.textContent =
                    result.error || result.message || "Unable to add puzzle.";

                addPuzzleMessage.style.color = "#b34b4b";
            }

        } catch (error) {

            console.error("Add Puzzle Error:", error);

            if (addPuzzleMessage) {
                addPuzzleMessage.textContent =
                    "Something went wrong. Check the browser console.";

                addPuzzleMessage.style.color = "#b34b4b";
            }
        }
    });
}


/* =========================================================
   INITIALIZE PAGE
========================================================= */

console.log("Puzzle.js loaded!");

console.log("Add Puzzle button:", addPuzzleButton);
console.log("Popup container:", addPuzzleContainer);

// Create the first row of input boxes.
createAnswerRow();

// Load today's holiday from the database.
loadHolidays();