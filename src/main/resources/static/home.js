document.addEventListener("DOMContentLoaded", async () => {
    const message = document.querySelector("#global-message");

    try {
        await window.examEase.ready;
        const counts = await window.examEase.request("/api/public/dashboard");
        Object.entries(counts).forEach(([type, count]) => {
            document.querySelectorAll(`[data-dashboard-count="${type}"]`).forEach(element => {
                element.textContent = count;
            });
        });
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    }
});
