document.addEventListener("DOMContentLoaded", async () => {
    const ready = await window.examEase.ready;
    if (!ready) {
        return;
    }

    const form = document.querySelector("#allocation-form");
    const dateInput = document.querySelector("#exam-date");
    const sessionInput = document.querySelector("#exam-session");
    const message = document.querySelector("#allocation-message");
    const grid = document.querySelector("#allocation-grid");
    const hallList = document.querySelector("#hall-list");
    const today = new Date();
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;

    function queryForSelection() {
        return new URLSearchParams({
            date: dateInput.value,
            session: sessionInput.value
        });
    }

    async function loadCharts() {
        const charts = await window.examEase.request(
            `/api/admin/reports/seating?${queryForSelection()}`);
        grid.replaceChildren();
        if (charts.length === 0) {
            const emptyMessage = window.examEase.makeElement(
                "p", "No seating plan is available for this date and session.");
            grid.append(emptyMessage);
            return;
        }

        charts.forEach(chart => grid.append(createHallChart(chart)));
    }

    function createHallChart(chart) {
        const card = window.examEase.makeElement("article", null, "card hall-card");
        const header = window.examEase.makeElement("div", null, "hall-card-header");
        const title = window.examEase.makeElement("h2", chart.hallId);
        const detail = window.examEase.makeElement(
            "span", `${chart.benches} benches · ${chart.seatsPerBench} seats each`, "muted");
        header.append(title, detail);
        card.append(header);

        chart.benchRows.forEach(bench => {
            const row = window.examEase.makeElement("div", null, "bench-row");
            row.style.setProperty("--seat-count", bench.seats.length);
            row.append(window.examEase.makeElement("span", `Bench ${bench.benchNumber}`, "bench-label"));
            bench.seats.forEach(seat => {
                const element = window.examEase.makeElement(
                    "div", null, seat.usn ? "seat" : "seat empty");
                element.setAttribute("aria-label", seat.usn
                    ? `${seat.studentName}, ${seat.usn}, ${seat.branch}`
                    : `Seat ${seat.seatNumber}, empty`);
                if (seat.usn) {
                    element.style.borderTopColor = branchColor(seat.branch);
                    element.append(
                        window.examEase.makeElement("strong", seat.usn),
                        window.examEase.makeElement("small", seat.branch));
                } else {
                    element.append(
                        window.examEase.makeElement("strong", "Empty"),
                        window.examEase.makeElement("small", `Seat ${seat.seatNumber}`));
                }
                row.append(element);
            });
            card.append(row);
        });
        return card;
    }

    function branchColor(branch) {
        const palette = ["#5BB5E8", "#F5C95B", "#DE667C", "#8BC9A6", "#A99AE2"];
        let hash = 0;
        for (const character of branch) {
            hash = (hash * 31 + character.charCodeAt(0)) >>> 0;
        }
        return palette[hash % palette.length];
    }

    async function loadHalls() {
        const halls = await window.examEase.request("/api/admin/halls");
        hallList.replaceChildren();
        halls.forEach(hall => {
            const card = window.examEase.makeElement("article", null, "card card-pad");
            card.append(
                window.examEase.makeElement("h3", hall.hallId),
                window.examEase.makeElement(
                    "p", `${hall.benches} benches · ${hall.seatsPerBench} seats per bench`),
                window.examEase.makeElement(
                    "p", hall.available ? "Available" : "Unavailable", "muted"));
            const button = window.examEase.makeElement(
                "button",
                hall.available ? "Make unavailable + reallocate" : "Make available + reallocate",
                hall.available ? "danger" : "secondary");
            button.type = "button";
            button.addEventListener("click", async () => {
                button.disabled = true;
                try {
                    const params = queryForSelection();
                    params.set("available", String(!hall.available));
                    const assignments = await window.examEase.request(
                        `/api/admin/halls/${encodeURIComponent(hall.hallId)}/availability?${params}`,
                        { method: "PUT" });
                    window.examEase.showMessage(
                        message, `Hall availability updated. ${assignments.length} students were seated.`, "success");
                    await Promise.all([loadHalls(), loadCharts()]);
                } catch (error) {
                    window.examEase.showMessage(message, error.message, "error");
                } finally {
                    button.disabled = false;
                }
            });
            card.append(button);
            hallList.append(card);
        });
        if (halls.length === 0) {
            hallList.append(window.examEase.makeElement("p", "Upload hall data to manage availability."));
        }
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
        try {
            const assignments = await window.examEase.request(
                `/api/admin/allocations?${queryForSelection()}`, { method: "POST" });
            window.examEase.showMessage(message, `Allocated seats for ${assignments.length} students.`, "success");
            await loadCharts();
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
            grid.replaceChildren();
        } finally {
            button.disabled = false;
        }
    });

    try {
        await Promise.all([loadHalls(), loadCharts()]);
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    }
});
