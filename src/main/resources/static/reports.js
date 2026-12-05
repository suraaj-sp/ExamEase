document.addEventListener("DOMContentLoaded", async () => {
    const ready = await window.examEase.ready;
    if (!ready) {
        return;
    }

    const form = document.querySelector("#report-form");
    const dateInput = document.querySelector("#report-date");
    const sessionInput = document.querySelector("#report-session");
    const hallInput = document.querySelector("#report-hall");
    const message = document.querySelector("#report-message");
    const charts = document.querySelector("#report-charts");
    const attendanceRows = document.querySelector("#attendance-rows");
    const seatingDownload = document.querySelector("#seating-download");
    const attendanceDownload = document.querySelector("#attendance-download");
    const submitButton = form.querySelector("button[type='submit']");
    const today = new Date();
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;

    function query() {
        return new URLSearchParams({ date: dateInput.value, session: sessionInput.value });
    }

    function createChart(chart) {
        const card = window.examEase.makeElement("article", null, "card hall-card");
        const heading = window.examEase.makeElement("div", null, "hall-card-header");
        heading.append(
            window.examEase.makeElement("h2", chart.hallId),
            window.examEase.makeElement(
                "span", `${chart.benches} benches · ${chart.seatsPerBench} seats each`, "muted"));
        card.append(heading);
        chart.benchRows.forEach(bench => {
            const row = window.examEase.makeElement("div", null, "bench-row");
            row.style.setProperty("--seat-count", bench.seats.length);
            row.append(window.examEase.makeElement(
                "span", `Bench ${bench.benchNumber}`, "bench-label"));
            bench.seats.forEach(seat => {
                const element = window.examEase.makeElement(
                    "div", null, seat.usn ? "seat" : "seat empty");
                if (seat.usn) {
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

    async function loadReports() {
        const params = query();
        const hallId = hallInput.value;
        const attendanceParams = new URLSearchParams(params);
        if (hallId) {
            attendanceParams.set("hallId", hallId);
        }
        const [seating, attendance] = await Promise.all([
            window.examEase.request(`/api/admin/reports/seating?${params}`),
            window.examEase.request(`/api/admin/reports/attendance?${attendanceParams}`)
        ]);

        charts.replaceChildren();
        seating.forEach(chart => charts.append(createChart(chart)));
        if (seating.length === 0) {
            charts.append(window.examEase.makeElement(
                "p", "No seating report is available for this date and session.", "empty-state"));
        }

        attendanceRows.replaceChildren();
        attendance.forEach(assignment => {
            const row = document.createElement("tr");
            [
                assignment.hallId,
                assignment.benchNumber,
                assignment.seatNumber,
                assignment.usn,
                assignment.studentName,
                assignment.branch,
                assignment.subjectCode
            ].forEach(value => row.append(window.examEase.makeElement("td", value)));
            attendanceRows.append(row);
        });
        if (attendance.length === 0) {
            const row = document.createElement("tr");
            const cell = window.examEase.makeElement("td", "No attendance rows found.", "empty-cell");
            cell.colSpan = 7;
            row.append(cell);
            attendanceRows.append(row);
        }

        seatingDownload.href = `/api/admin/reports/seating.csv?${params}`;
        attendanceDownload.href = `/api/admin/reports/attendance.csv?${attendanceParams}`;
        setDownloadState(seatingDownload, seating.length > 0);
        setDownloadState(attendanceDownload, attendance.length > 0);
        document.querySelector("#report-plan-count").textContent = seating.length;
        document.querySelector("#report-attendance-count").textContent = attendance.length;
        document.querySelector("#report-hall-count").textContent =
            new Set(seating.map(chart => chart.hallId)).size;
        window.examEase.showMessage(
            message,
            seating.length === 0 && attendance.length === 0
                ? "No reports were found for this selection."
                : "Reports updated.",
            seating.length === 0 && attendance.length === 0 ? "warning" : "success");
    }

    function setDownloadState(link, enabled) {
        link.setAttribute("aria-disabled", String(!enabled));
        link.tabIndex = enabled ? 0 : -1;
        link.classList.toggle("is-disabled", !enabled);
        if (!enabled) {
            link.href = "#";
        }
    }

    [seatingDownload, attendanceDownload].forEach(link => {
        link.addEventListener("click", event => {
            if (link.getAttribute("aria-disabled") === "true") {
                event.preventDefault();
            }
        });
    });

    form.addEventListener("submit", async event => {
        event.preventDefault();
        submitButton.disabled = true;
        form.setAttribute("aria-busy", "true");
        try {
            await loadReports();
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
        } finally {
            submitButton.disabled = false;
            form.removeAttribute("aria-busy");
        }
    });
    document.querySelector("#print-button").addEventListener("click", () => window.print());

    try {
        const halls = await window.examEase.request("/api/admin/halls");
        halls.forEach(hall => {
            const option = document.createElement("option");
            option.value = hall.hallId;
            option.textContent = hall.hallId;
            hallInput.append(option);
        });
        submitButton.disabled = true;
        form.setAttribute("aria-busy", "true");
        await loadReports();
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    } finally {
        submitButton.disabled = false;
        form.removeAttribute("aria-busy");
    }
});
