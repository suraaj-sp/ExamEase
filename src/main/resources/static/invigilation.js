document.addEventListener("DOMContentLoaded", async () => {
    const ready = await window.examEase.ready;
    if (!ready) {
        return;
    }

    const form = document.querySelector("#duty-form");
    const dateInput = document.querySelector("#duty-date");
    const sessionInput = document.querySelector("#duty-session");
    const message = document.querySelector("#duty-message");
    const tableBody = document.querySelector("#duty-rows");
    const downloadButton = document.querySelector("#download-duties");
    let duties = [];
    const today = new Date();
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;

    function query() {
        return new URLSearchParams({ date: dateInput.value, session: sessionInput.value });
    }

    function renderDuties() {
        tableBody.replaceChildren();
        duties.forEach(duty => {
            const row = document.createElement("tr");
            [
                duty.date,
                duty.session,
                duty.hallId,
                `${duty.invigilatorName} (${duty.invigilatorId})`,
                duty.dutyCount
            ].forEach(value => row.append(window.examEase.makeElement("td", value)));
            tableBody.append(row);
        });
        if (duties.length === 0) {
            const row = document.createElement("tr");
            const cell = window.examEase.makeElement(
                "td", "No duty assignments for this date and session.", "empty-cell");
            cell.colSpan = 5;
            row.append(cell);
            tableBody.append(row);
        }

        document.querySelector("#duty-total").textContent = duties.length;
        document.querySelector("#duty-halls").textContent =
            new Set(duties.map(duty => duty.hallId)).size;
        document.querySelector("#duty-invigilators").textContent =
            new Set(duties.map(duty => duty.invigilatorId)).size;
        downloadButton.disabled = duties.length === 0;
    }

    async function loadDuties() {
        tableBody.replaceChildren();
        const loadingRow = document.createElement("tr");
        const loadingCell = window.examEase.makeElement("td", "Loading assignments…", "empty-cell");
        loadingCell.colSpan = 5;
        loadingRow.append(loadingCell);
        tableBody.append(loadingRow);
        duties = await window.examEase.request(`/api/admin/invigilation?${query()}`);
        renderDuties();
    }

    function downloadCsv() {
        const rows = [
            ["Date", "Session", "Hall", "Invigilator", "Invigilator ID", "Total duty count"],
            ...duties.map(duty => [
                duty.date,
                duty.session,
                duty.hallId,
                duty.invigilatorName,
                duty.invigilatorId,
                duty.dutyCount
            ])
        ];
        const csv = rows.map(row => row.map(value =>
            `"${String(value ?? "").replaceAll('"', '""')}"`).join(",")).join("\r\n");
        const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
        const link = document.createElement("a");
        link.href = url;
        link.download = `invigilation-${dateInput.value}-${sessionInput.value.toLowerCase()}.csv`;
        document.body.append(link);
        link.click();
        link.remove();
        window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
        form.setAttribute("aria-busy", "true");
        try {
            await window.examEase.request(`/api/admin/invigilation/assign?${query()}`, {
                method: "POST"
            });
            await loadDuties();
            window.examEase.showMessage(message, "Invigilators assigned successfully.", "success");
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
        } finally {
            button.disabled = false;
            form.removeAttribute("aria-busy");
        }
    });

    document.querySelector("#print-duties").addEventListener("click", () => window.print());
    downloadButton.addEventListener("click", downloadCsv);

    try {
        await loadDuties();
    } catch (error) {
        const row = document.createElement("tr");
        const cell = window.examEase.makeElement("td", error.message, "empty-cell");
        cell.colSpan = 5;
        row.append(cell);
        tableBody.replaceChildren(row);
        window.examEase.showMessage(message, error.message, "error");
        document.querySelector("#duty-total").textContent = "—";
        document.querySelector("#duty-halls").textContent = "—";
        document.querySelector("#duty-invigilators").textContent = "—";
    }
});
