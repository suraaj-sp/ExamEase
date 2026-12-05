package com.examease.controller;

import com.examease.exception.ResourceNotFoundException;
import com.examease.model.SeatAssignment;
import com.examease.repository.Repository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class DashboardController {
    private final Repository repository;

    public DashboardController(Repository repository) {
        this.repository = repository;
    }

    @GetMapping("/dashboard")
    public DashboardSummary dashboard() {
        return new DashboardSummary(
                repository.findStudents().size(),
                repository.findHalls().size(),
                repository.findInvigilators().size(),
                repository.findExams().size());
    }

    @GetMapping("/students/{usn}/seat")
    public List<SeatAssignment> findStudentSeat(@PathVariable String usn) {
        List<SeatAssignment> assignments = repository.findSeatAssignments().stream()
                .filter(assignment -> assignment.usn().equalsIgnoreCase(usn.trim()))
                .sorted(Comparator.comparing(SeatAssignment::date)
                        .thenComparing(SeatAssignment::session))
                .toList();
        if (assignments.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No seat assignment was found for USN " + usn + ".");
        }
        return assignments;
    }

    public record DashboardSummary(int students, int halls, int invigilators, int exams) {
    }
}
