document.addEventListener("DOMContentLoaded", async () => {
    await window.examEase.ready;
    const form = document.querySelector("#login-form");
    const message = document.querySelector("#login-message");
    form.addEventListener("submit", async event => {
        event.preventDefault();
        const passwordInput = document.querySelector("#admin-password");
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
        try {
            await window.examEase.request("/api/auth/login", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ password: passwordInput.value })
            });
            passwordInput.value = "";
            const requestedNext = new URLSearchParams(window.location.search).get("next");
            const next = requestedNext
                ? new URL(requestedNext, window.location.origin)
                : new URL("/allocate.html", window.location.origin);
            const safeDestination = next.origin === window.location.origin
                && window.examEase.isAllowedNext(next.pathname)
                ? `${next.pathname}${next.search}`
                : "/allocate.html";
            window.location.replace(safeDestination);
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
        } finally {
            button.disabled = false;
        }
    });
});
