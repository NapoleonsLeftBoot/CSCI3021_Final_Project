"use strict";

// Forms
const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");

// Navigation tabs
const loginTab = document.getElementById("login-tab");
const registerTab = document.getElementById("register-tab");

// Response message
const authMessage = document.getElementById("auth-message");

let submitting = false;


// Display response messages
function showMessage(message, type = "") {

    authMessage.textContent = message;
    authMessage.className = "auth-message";

    if (type) {
        authMessage.classList.add(type);
    }
}


// Switch between login and registration
function showForm(formType) {

    if (submitting) {
        return;
    }

    const isLogin = formType === "login";

    loginForm.hidden = !isLogin;
    registerForm.hidden = isLogin;

    loginTab.classList.toggle("active", isLogin);
    registerTab.classList.toggle("active", !isLogin);

    showMessage("");
}


// Tab event listeners
loginTab.addEventListener("click", () => {
    showForm("login");
});

registerTab.addEventListener("click", () => {
    showForm("register");
});

document.getElementById("show-register")
        .addEventListener("click", () => {
            showForm("register");
        });

document.getElementById("show-login")
        .addEventListener("click", () => {
            showForm("login");
        });


// Submit form data to the Java backend
async function sendRequest(endpoint, form) {

    const formData = new URLSearchParams();

    formData.set(
        "username",
        form.elements.username.value.trim()
    );

    formData.set(
        "password",
        form.elements.password.value
    );

    const response = await fetch(endpoint, {

        method: "POST",

        headers: {
            "Content-Type":
                "application/x-www-form-urlencoded; charset=UTF-8",

            "Accept": "application/json"
        },

        credentials: "same-origin",

        body: formData.toString()
    });

    const result = await response.json();

    if (!response.ok || !result.success) {

        throw new Error(
            result.error || "Authentication failed."
        );
    }

    return result;
}


// Login form submission
loginForm.addEventListener("submit", async (event) => {

    event.preventDefault();

    if (submitting) {
        return;
    }

    const submitButton =
        loginForm.querySelector('button[type="submit"]');

    const password = loginForm.elements.password.value;

    if (new TextEncoder().encode(password).length > 72) {

        showMessage(
            "Password cannot exceed 72 bytes.",
            "error"
        );

        return;
    }

    submitting = true;
    submitButton.disabled = true;
    submitButton.textContent = "Logging in...";

    showMessage("");

    try {

        await sendRequest("api/login", loginForm);

        showMessage(
            "Login successful!",
            "success"
        );

        // The backend has now created an authenticated session.
        window.location.href = "index.html";

    } catch (error) {

        showMessage(
            error instanceof SyntaxError
                ? "Unexpected response from the server."
                : error.message,
            "error"
        );

    } finally {

        submitting = false;
        submitButton.disabled = false;
        submitButton.textContent = "Login";
    }

});


// Registration form submission
registerForm.addEventListener("submit", async (event) => {

    event.preventDefault();

    if (submitting) {
        return;
    }

    const username =
        document.getElementById("register-username").value.trim();

    const password =
        document.getElementById("register-password").value;

    const confirmPassword =
        document.getElementById("confirm-password").value;

    const submitButton =
        registerForm.querySelector('button[type="submit"]');


    // Validate password confirmation
    if (password !== confirmPassword) {

        showMessage(
            "Passwords do not match.",
            "error"
        );

        return;
    }


    // Validate password length
    if (password.length < 8 ||
        new TextEncoder().encode(password).length > 72) {

        showMessage(
            "Password must contain at least 8 characters " +
            "and cannot exceed 72 bytes.",
            "error"
        );

        return;
    }

    submitting = true;
    submitButton.disabled = true;
    submitButton.textContent = "Creating Account...";

    showMessage("");

    let registered = false;

    try {

        await sendRequest("api/register", registerForm);

        registered = true;

        registerForm.reset();

    } catch (error) {

        showMessage(
            error instanceof SyntaxError
                ? "Unexpected response from the server."
                : error.message,
            "error"
        );

    } finally {

        submitting = false;
        submitButton.disabled = false;
        submitButton.textContent = "Create Account";
    }

    if (registered) {

        // Return to the login form
        showForm("login");

        document.getElementById("login-username").value =
            username;

        document.getElementById("login-password").focus();

        showMessage(
            "Account created successfully! You may now log in.",
            "success"
        );
    }

});