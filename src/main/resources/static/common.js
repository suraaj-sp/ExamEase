(() => {
    const adminPaths = ["/upload.html", "/allocate.html", "/invigilation.html", "/reports.html"];
    const allowedNextPaths = [...adminPaths, "/"];

    async function request(url, options = {}) {
        const response = await fetch(url, {
            credentials: "same-origin",
            ...options
        });
        const contentType = response.headers.get("content-type") || "";
        const body = contentType.includes("application/json")
            ? await response.json()
            : await response.text();

        if (!response.ok) {
            throw new Error(body && typeof body === "object" && body.message
                ? body.message
                : "The request could not be completed.");
        }
        return body;
    }

    function showMessage(element, message, kind = "") {
        if (!element) {
            return;
        }
        element.textContent = message;
        element.className = `message ${kind}`.trim();
    }

    function makeElement(tagName, text, className = "") {
        const element = document.createElement(tagName);
        if (text !== undefined && text !== null) {
            element.textContent = String(text);
        }
        if (className) {
            element.className = className;
        }
        return element;
    }

    async function initializeNavigation() {
        const statusElement = document.querySelector("#auth-status");
        const loginLink = document.querySelector("#login-link");
        const logoutButton = document.querySelector("#logout-button");
        let authenticated = false;

        try {
            const status = await request("/api/auth/status");
            authenticated = status.authenticated;
            if (statusElement) {
                statusElement.textContent = authenticated ? "Admin signed in" : "Guest";
            }
        } catch (error) {
            if (statusElement) {
                statusElement.textContent = "Server unavailable";
            }
        }

        if (loginLink) {
            loginLink.hidden = authenticated;
        }
        if (logoutButton) {
            logoutButton.hidden = !authenticated;
            logoutButton.addEventListener("click", async () => {
                try {
                    await request("/api/auth/logout", { method: "POST" });
                    window.location.href = "/";
                } catch (error) {
                    if (statusElement) {
                        statusElement.textContent = error.message;
                    }
                }
            });
        }

        if (document.body.dataset.adminPage === "true" && !authenticated) {
            const returnPath = window.location.pathname + window.location.search;
            window.location.replace(`/login.html?next=${encodeURIComponent(returnPath)}`);
        }
        return authenticated;
    }

    const ready = initializeNavigation();
    window.examEase = Object.freeze({
        request,
        showMessage,
        makeElement,
        ready,
        isAllowedNext(path) {
            return allowedNextPaths.includes(path);
        }
    });
})();
