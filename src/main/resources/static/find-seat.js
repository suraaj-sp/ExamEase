document.addEventListener("DOMContentLoaded", () => {
    const form = document.querySelector("#lookup-form");
    const usnInput = document.querySelector("#student-usn");
    const message = document.querySelector("#lookup-message");
    const results = document.querySelector("#seat-results");

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const usn = usnInput.value.trim();
        results.replaceChildren();
        try {
            const assignments = await window.examEase.request(
                `/api/public/students/${encodeURIComponent(usn)}/seat`);
            assignments.forEach(assignment => {
                const card = window.examEase.makeElement("article", null, "seat-result-item");
                card.append(
                    window.examEase.makeElement("span", `${assignment.date} · ${assignment.session}`),
                    window.examEase.makeElement("strong", assignment.hallId),
                    window.examEase.makeElement(
                        "span", `Bench ${assignment.benchNumber}, Seat ${assignment.seatNumber}`),
                    window.examEase.makeElement("span", assignment.subjectCode));
                results.append(card);
            });
            window.examEase.showMessage(message, "Seat assignment found.", "success");
        } catch (error) {
            window.examEase.showMessage(message, error.message, "error");
        }
    });
});
