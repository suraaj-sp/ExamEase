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
    const today = new Date();
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;

    function query() {
        return new URLSearchParams({ date: dateInput.value, session: sessionInput.value });
    }

    async function loadDuties() {
        const duties = await window.examEase.request(
            `/api/admin/invigilation?${query()}`);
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
                "td", "No duty assignments for this selection.");
            cell.colSpan = 5;
            row.append(cell);
            tableBody.append(row);
        }
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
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
        }
    });

    try {
        await loadDuties();
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    }
});
