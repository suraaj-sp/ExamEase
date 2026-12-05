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
            const fileInput = form.querySelector("input[type='file']");
            const file = fileInput.files[0];
            const button = form.querySelector("button[type='submit']");
            if (!file) {
                window.examEase.showMessage(message, "Choose a CSV file first.", "error");
                return;
            }
            button.disabled = true;
            try {
                const csv = await file.text();
                const result = await window.examEase.request(`/api/admin/upload/${type}`, {
                    method: "POST",
                    body: new FormData(form)
                });
                let backupSaved = false;
                let backupError = "";
                try {
                    backupSaved = window.examEase.saveCsvBackup(type, csv);
                } catch (error) {
                    backupError = ` (${error.message})`;
                }
                const status = backupSaved
                    ? `${result.message} A browser-session backup is saved until this tab closes.`
                    : `${result.message} The browser-session backup could not be saved${backupError}; Render may lose the upload if its service restarts.`;
                window.examEase.showMessage(message, status, backupSaved ? "success" : "warning");
                form.reset();
            } catch (error) {
                window.examEase.showMessage(message, error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
    });
});
