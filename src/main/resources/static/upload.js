document.addEventListener("DOMContentLoaded", async () => {
    const ready = await window.examEase.ready;
    if (!ready) {
        return;
    }

    const message = document.querySelector("#upload-message");
    document.querySelectorAll(".upload-card").forEach(form => {
        form.addEventListener("submit", async event => {
            event.preventDefault();
            const type = form.dataset.type;
            const button = form.querySelector("button[type='submit']");
            button.disabled = true;
            try {
                const result = await window.examEase.request(`/api/admin/upload/${type}`, {
                    method: "POST",
                    body: new FormData(form)
                });
                window.examEase.showMessage(message, result.message, "success");
                form.reset();
            } catch (error) {
                window.examEase.showMessage(message, error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
    });
});
