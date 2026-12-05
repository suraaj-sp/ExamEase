document.addEventListener("DOMContentLoaded", async () => {
    const ready = await window.examEase.ready;
    if (!ready) {
        return;
    }

    const summaryMessage = document.querySelector("#upload-message");
    document.querySelectorAll(".upload-card").forEach(form => {
        form.addEventListener("submit", async event => {
            event.preventDefault();
            const type = form.dataset.type;
            const fileInput = form.querySelector("input[type='file']");
            const file = fileInput.files[0];
            const button = form.querySelector("button[type='submit']");
            const message = form.querySelector(".upload-status");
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
                const allBackupsSaved = backupSaved && window.examEase.hasAllCsvBackups();
                let status;
                if (!backupSaved) {
                    status = `${result.message} The browser-session backup could not be saved${backupError}; Render may lose the upload if its service restarts.`;
                } else if (allBackupsSaved) {
                    status = `${result.message} All four CSV files are uploaded and backed up in this browser tab.`;
                } else {
                    status = `${result.message} A browser-session backup is saved until this tab closes.`;
                }
                window.examEase.showMessage(message, status, backupSaved ? "success" : "warning");
                if (allBackupsSaved) {
                    window.examEase.showMessage(
                        summaryMessage,
                        "All four CSV files have been uploaded and backed up in this browser tab.",
                        "success");
                }
                form.reset();
            } catch (error) {
                window.examEase.showMessage(message, error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
    });
});
