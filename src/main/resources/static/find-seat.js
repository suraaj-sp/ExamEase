document.addEventListener("DOMContentLoaded", () => {
    const form = document.querySelector("#lookup-form");
    const usnInput = document.querySelector("#student-usn");
    const message = document.querySelector("#lookup-message");
    const results = document.querySelector("#seat-results");
    const submitButton = form.querySelector("button[type='submit']");

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const usn = usnInput.value.trim();
        results.replaceChildren();
        if (!usn) {
            window.examEase.showMessage(message, "Enter your USN to search.", "error");
            return;
        }

        submitButton.disabled = true;
        form.setAttribute("aria-busy", "true");
        window.examEase.showMessage(message, "Searching for your seat…", "warning");
        try {
            const assignments = await window.examEase.request(
                `/api/public/students/${encodeURIComponent(usn)}/seat`);
            if (assignments.length === 0) {
                window.examEase.showMessage(message, "No seat assignment was found for this USN.", "warning");
                results.append(window.examEase.makeElement(
                    "p", "No matching seat assignment was found.", "empty-state"));
                return;
            }

            assignments.forEach(assignment => {
                const card = window.examEase.makeElement("article", null, "seat-result-item seat-ticket");
                const heading = window.examEase.makeElement("div", null, "ticket-heading");
                heading.append(
                    window.examEase.makeElement("span", "Exam seating pass", "eyebrow"),
                    window.examEase.makeElement("span", `${assignment.date} · ${assignment.session}`, "ticket-date"));
                const hall = window.examEase.makeElement("div", null, "ticket-hall");
                hall.append(
                    window.examEase.makeElement("span", "Your exam hall", "ticket-label"),
                    window.examEase.makeElement("strong", assignment.hallId));
                const details = window.examEase.makeElement("div", null, "ticket-details");
                [
                    ["USN", usn],
                    ["Bench", assignment.benchNumber],
                    ["Seat", assignment.seatNumber],
                    ["Subject", assignment.subjectCode]
                ].forEach(([label, value]) => {
                    const detail = window.examEase.makeElement("div", null, "ticket-detail");
                    detail.append(
                        window.examEase.makeElement("span", label, "ticket-label"),
                        window.examEase.makeElement("strong", value));
                    details.append(detail);
                });
                card.append(heading, hall, details);
                results.append(card);
            });
            window.examEase.showMessage(message, "Seat assignment found.", "success");
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
            results.append(window.examEase.makeElement(
                "p", "Check the USN and try again.", "empty-state"));
        } finally {
            submitButton.disabled = false;
            form.removeAttribute("aria-busy");
        }
    });
});
