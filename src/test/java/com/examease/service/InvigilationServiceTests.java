package com.examease.service;

import com.examease.exception.InvalidInputException;
import com.examease.model.DutyAssignment;
import com.examease.model.Exam;
import com.examease.model.Invigilator;
import com.examease.model.SeatAssignment;
import com.examease.repository.CsvRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvigilationServiceTests {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 10);

    @TempDir
    Path dataDirectory;

    private CsvRepository repository;
    private InvigilationService invigilationService;

    @BeforeEach
    void setUp() {
        repository = new CsvRepository(dataDirectory.toString());
        invigilationService = new InvigilationService(repository);
        repository.saveExams(List.of(
                new Exam("EX-CSE", "CS101", "CSE", DATE, "Morning"),
                new Exam("EX-ECE", "EC101", "ECE", DATE, "Morning")));
        repository.replaceSeatAssignments(DATE, "Morning", List.of(
                assignment("H1", "EX-CSE", "CS101"),
                assignment("H2", "EX-ECE", "EC101")));
    }

    @Test
    void assignsEligibleInvigilatorsOncePerHallByLowestWorkload() {
        repository.saveInvigilators(List.of(
                invigilator("I1", "CSE", "MA101"),
                invigilator("I2", "ADMIN", "CS101"),
                invigilator("I3", "ADMIN", "EC101")));
        repository.replaceDutyAssignments(LocalDate.of(2026, 12, 9), "Morning", List.of(
                new DutyAssignment(LocalDate.of(2026, 12, 9), "Morning",
                        "OLD", "I2", "Invigilator 2")));

        List<DutyAssignment> duties =
                invigilationService.assignDuties(DATE, "Morning");

        assertEquals(2, duties.size());
        assertEquals(2, duties.stream().map(DutyAssignment::invigilatorId).distinct().count());
        assertEquals("I3", dutyForHall(duties, "H1").invigilatorId());
        assertEquals("I1", dutyForHall(duties, "H2").invigilatorId());
    }

    @Test
    void explainsWhenNoInvigilatorIsEligibleForHall() {
        repository.saveInvigilators(List.of(invigilator("I1", "CSE", "MA101")));

        InvalidInputException exception = assertThrows(InvalidInputException.class,
                () -> invigilationService.assignDuties(DATE, "Morning"));

        assertTrue(exception.getMessage().contains("No eligible invigilator"));
    }

    private Invigilator invigilator(String id, String department, String subject) {
        return new Invigilator(id, "Invigilator " + id, department, List.of(subject));
    }

    private SeatAssignment assignment(String hallId, String examId, String subjectCode) {
        return new SeatAssignment("USN-" + hallId, "Student " + hallId,
                examId.equals("EX-CSE") ? "CSE" : "ECE", examId, subjectCode,
                DATE, "Morning", hallId, 1, 1);
    }

    private DutyAssignment dutyForHall(List<DutyAssignment> duties, String hallId) {
        return duties.stream()
                .filter(duty -> duty.hallId().equals(hallId))
                .findFirst()
                .orElseThrow();
    }
}
