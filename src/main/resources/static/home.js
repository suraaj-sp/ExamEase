document.addEventListener("DOMContentLoaded", async () => {
    const message = document.querySelector("#global-message");
    try {
        const counts = await window.examEase.request("/api/public/dashboard");
        document.querySelector("#student-count").textContent = counts.students;
        document.querySelector("#hall-count").textContent = counts.halls;
        document.querySelector("#invigilator-count").textContent = counts.invigilators;
        document.querySelector("#exam-count").textContent = counts.exams;
    } catch (error) {
        window.examEase.showMessage(message, error.message, "error");
    }
});
