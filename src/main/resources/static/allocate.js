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
    const hallControls = document.querySelector("#hall-controls");
    const legend = document.querySelector("#branch-legend");
    const today = new Date();
    let halls = [];
    let charts = [];
    let selectedHallId = "";
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;

    function queryForSelection() {
        return new URLSearchParams({
            date: dateInput.value,
            session: sessionInput.value
        });
    }

    function updateSummary() {
        const assignedStudents = charts.reduce((total, chart) => total + chart.benchRows
            .flatMap(bench => bench.seats)
            .filter(seat => seat.usn).length, 0);
        const availableHalls = halls.filter(hall => hall.available);
        const availableSeats = availableHalls.reduce(
            (total, hall) => total + Number(hall.benches) * Number(hall.seatsPerBench), 0);
        document.querySelector("#allocation-student-total").textContent = assignedStudents;
        document.querySelector("#allocation-plan-halls").textContent = charts.length;
        document.querySelector("#allocation-available-halls").textContent = availableHalls.length;
        document.querySelector("#allocation-available-seats").textContent = availableSeats;
    }

    function renderHallTabs() {
        hallList.replaceChildren();
        if (halls.length === 0) {
            grid.removeAttribute("aria-labelledby");
            hallList.append(window.examEase.makeElement("p", "Upload hall data to manage availability.", "empty-state"));
            return;
        }

        halls.forEach((hall, index) => {
            const tab = window.examEase.makeElement("button", null, "hall-tab");
            tab.type = "button";
            tab.id = `hall-tab-${index + 1}`;
            tab.setAttribute("role", "tab");
            tab.setAttribute("aria-controls", "allocation-grid");
            tab.setAttribute("aria-selected", String(hall.hallId === selectedHallId));
            if (hall.hallId === selectedHallId) {
                grid.setAttribute("aria-labelledby", tab.id);
            }
            tab.append(
                window.examEase.makeElement("strong", hall.hallId),
                window.examEase.makeElement(
                    "small", hall.available ? "Available" : "Unavailable", hall.available ? "status-available" : "status-unavailable"));
            tab.addEventListener("click", () => {
                selectedHallId = hall.hallId;
                renderHallTabs();
                renderHallControls();
                renderSelectedChart();
            });
            hallList.append(tab);
        });
    }

    function renderHallControls() {
        hallControls.replaceChildren();
        const hall = halls.find(item => item.hallId === selectedHallId);
        if (!hall) {
            return;
        }

        const details = window.examEase.makeElement(
            "p",
            `${hall.benches} benches · ${hall.seatsPerBench} seats per bench`,
            "hall-capacity");
        const status = window.examEase.makeElement(
            "span",
            hall.available ? "Available" : "Unavailable",
            `hall-status-pill ${hall.available ? "is-available" : "is-unavailable"}`);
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
                    message,
                    `Hall availability updated. ${assignments.length} students were seated.`,
                    "success");
                await Promise.all([loadHalls(), loadCharts()]);
            } catch (error) {
                window.examEase.showMessage(message, error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
        hallControls.append(details, status, button);
    }

    function renderLegend(chart) {
        legend.replaceChildren();
        const branches = [...new Set(chart.benchRows
            .flatMap(bench => bench.seats)
            .filter(seat => seat.usn)
            .map(seat => seat.branch))].sort();
        branches.forEach(branch => {
            const item = window.examEase.makeElement("span", null, "legend-item");
            const swatch = window.examEase.makeElement("span", null, "legend-swatch");
            swatch.style.setProperty("--branch-color", branchColor(branch));
            swatch.setAttribute("aria-hidden", "true");
            item.append(swatch, window.examEase.makeElement("span", branch));
            legend.append(item);
        });
    }

    function renderSelectedChart() {
        grid.replaceChildren();
        legend.replaceChildren();
        const chart = charts.find(item => item.hallId === selectedHallId);
        if (!chart) {
            const text = charts.length === 0
                ? "No seating plan is available for this date and session."
                : `No seating plan is available for ${selectedHallId || "this hall"} in this session.`;
            grid.append(window.examEase.makeElement("p", text, "empty-state"));
            return;
        }
        renderLegend(chart);
        grid.append(createHallChart(chart));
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
                    element.style.setProperty("--branch-color", branchColor(seat.branch));
                    element.dataset.tooltip = `${seat.studentName} · ${seat.usn}`;
                    element.tabIndex = 0;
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
        for (const character of String(branch || "")) {
            hash = (hash * 31 + character.charCodeAt(0)) >>> 0;
        }
        return palette[hash % palette.length];
    }

    async function loadHalls() {
        halls = await window.examEase.request("/api/admin/halls");
        if (!halls.some(hall => hall.hallId === selectedHallId)) {
            selectedHallId = halls[0]?.hallId || "";
        }
        renderHallTabs();
        renderHallControls();
        updateSummary();
    }

    async function loadCharts() {
        charts = await window.examEase.request(
            `/api/admin/reports/seating?${queryForSelection()}`);
        if (!halls.some(hall => hall.hallId === selectedHallId) && charts.length > 0) {
            selectedHallId = charts[0].hallId;
        }
        renderHallTabs();
        renderSelectedChart();
        updateSummary();
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
        form.setAttribute("aria-busy", "true");
        try {
            const assignments = await window.examEase.request(
                `/api/admin/allocations?${queryForSelection()}`, { method: "POST" });
            window.examEase.showMessage(message, `Allocated seats for ${assignments.length} students.`, "success");
            await loadCharts();
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
            grid.replaceChildren(window.examEase.makeElement("p", error.message, "empty-state"));
        } finally {
            button.disabled = false;
            form.removeAttribute("aria-busy");
        }
    });

    try {
        await Promise.all([loadHalls(), loadCharts()]);
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    }
});
