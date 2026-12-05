package com.examease.service;

import com.examease.exception.CapacityOverflowException;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.SeatAssignment;
import com.examease.model.Student;
import com.examease.repository.CsvRepository;
import com.examease.rules.BranchRule;
import com.examease.rules.ConsecutiveUsnRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AllocationServiceTests {
    private static final LocalDate EXAM_DATE = LocalDate.of(2026, 12, 10);

    @TempDir
    Path dataDirectory;

    private CsvRepository repository;
    private AllocationService allocationService;

    @BeforeEach
    void setUp() {
        repository = new CsvRepository(dataDirectory.toString());
        allocationService = new AllocationService(repository,
                List.of(new BranchRule(), new ConsecutiveUsnRule()));
        repository.saveExams(List.of(
                new Exam("EX-CSE", "CS101", "CSE", EXAM_DATE, "Morning"),
                new Exam("EX-ECE", "EC101", "ECE", EXAM_DATE, "Morning")));
    }

    @Test
    void spacesSameBranchAndConsecutiveUsnsAcrossTheHall() {
        repository.saveHalls(List.of(new Hall("H1", 12, 2, true)));
        repository.saveStudents(List.of(
                student("CS001", "CSE", "CS101"),
                student("CS002", "ECE", "EC101"),
                student("CS003", "CSE", "CS101"),
                student("CS004", "ECE", "EC101"),
                student("CS005", "CSE", "CS101"),
                student("CS006", "ECE", "EC101")));

        List<SeatAssignment> assignments =
                allocationService.allocate(EXAM_DATE, "Morning");

        assertEquals(6, assignments.size());
        assertNoAdjacentConflicts(assignments);
        assertEquals(6, repository.findSeatAssignments(EXAM_DATE, "Morning").size());
    }

    @Test
    void reportsOverflowWhenSpacingRulesPreventSeatingEveryone() {
        repository.saveHalls(List.of(new Hall("H1", 1, 2, true)));
        repository.saveStudents(List.of(
                student("CSE001", "CSE", "CS101"),
                student("CSE002", "CSE", "CS101")));

        assertThrows(CapacityOverflowException.class,
                () -> allocationService.allocate(EXAM_DATE, "Morning"));
        assertTrue(repository.findSeatAssignments().isEmpty());
    }

    @Test
    void allocatesAllSixtyProvidedSampleStudents() throws Exception {
        CsvImportService imports = new CsvImportService(repository);
        imports.importStudents(Files.readString(Path.of("sample-data/students.csv")));
        imports.importHalls(Files.readString(Path.of("sample-data/halls.csv")));
        imports.importExams(Files.readString(Path.of("sample-data/exams.csv")));

        List<SeatAssignment> assignments =
                allocationService.allocate(EXAM_DATE, "Morning");

        assertEquals(60, assignments.size());
        assertNoAdjacentConflicts(assignments);
    }

    @Test
    void marksHallUnavailableAndReallocatesWithoutUsingIt() throws Exception {
        CsvImportService imports = new CsvImportService(repository);
        imports.importStudents(Files.readString(Path.of("sample-data/students.csv")));
        imports.importHalls(Files.readString(Path.of("sample-data/halls.csv")));
        imports.importExams(Files.readString(Path.of("sample-data/exams.csv")));

        List<SeatAssignment> assignments = allocationService
                .setHallAvailabilityAndReallocate("HALL-A", false, EXAM_DATE, "Morning");

        assertEquals(60, assignments.size());
        assertTrue(assignments.stream().noneMatch(seat -> seat.hallId().equals("HALL-A")));
        assertTrue(repository.findHalls().stream()
                .filter(hall -> hall.getHallId().equals("HALL-A"))
                .noneMatch(Hall::isAvailable));
        assertNoAdjacentConflicts(assignments);
    }

    private Student student(String usn, String branch, String subjectCode) {
        return new Student(usn, usn, branch, List.of(subjectCode));
    }

    private void assertNoAdjacentConflicts(List<SeatAssignment> assignments) {
        for (int firstIndex = 0; firstIndex < assignments.size(); firstIndex++) {
            SeatAssignment first = assignments.get(firstIndex);
            for (int secondIndex = firstIndex + 1; secondIndex < assignments.size(); secondIndex++) {
                SeatAssignment second = assignments.get(secondIndex);
                boolean sameHall = first.hallId().equals(second.hallId());
                boolean adjacent = first.benchNumber() == second.benchNumber()
                        || (first.seatNumber() == second.seatNumber()
                        && Math.abs(first.benchNumber() - second.benchNumber()) == 1);
                if (sameHall && adjacent) {
                    boolean sameBranch = first.branch().equalsIgnoreCase(second.branch());
                    boolean consecutiveUsns = first.usn().matches("^(.+?)(\\d+)$")
                            && second.usn().matches("^(.+?)(\\d+)$")
                            && first.usn().replaceAll("\\d+$", "")
                            .equalsIgnoreCase(second.usn().replaceAll("\\d+$", ""))
                            && Math.abs(Integer.parseInt(first.usn().replaceAll("^.*?(\\d+)$", "$1"))
                            - Integer.parseInt(second.usn().replaceAll("^.*?(\\d+)$", "$1"))) == 1;
                    assertTrue(!sameBranch && !consecutiveUsns,
                            "Conflicting students were seated adjacent to each other.");
                }
            }
        }
    }
}
