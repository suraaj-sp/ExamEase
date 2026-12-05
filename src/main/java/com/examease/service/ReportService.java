package com.examease.service;

import com.examease.exception.InvalidInputException;
import com.examease.model.Bench;
import com.examease.model.Hall;
import com.examease.model.SeatAssignment;
import com.examease.repository.Repository;
import com.examease.util.CsvTable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {
    private static final List<String> ATTENDANCE_HEADERS = List.of(
            "date", "session", "hallId", "bench", "seat", "usn",
            "studentName", "branch", "examId", "subjectCode");

    private final Repository repository;

    public ReportService(Repository repository) {
        this.repository = repository;
    }

    public List<HallChart> seatingChart(LocalDate date, String session) {
        List<SeatAssignment> assignments = attendanceSheet(date, session, null);
        Map<String, List<SeatAssignment>> byHall = new HashMap<>();
        assignments.forEach(assignment ->
                byHall.computeIfAbsent(assignment.hallId(), ignored -> new ArrayList<>()).add(assignment));
        Map<String, Hall> hallsById = new HashMap<>();
        repository.findHalls().forEach(hall -> hallsById.put(hall.getHallId(), hall));

        return byHall.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> {
                    Hall hall = hallsById.get(entry.getKey());
                    if (hall == null) {
                        throw new InvalidInputException(
                                "Hall " + entry.getKey() + " has no current capacity record.");
                    }
                    Map<String, SeatAssignment> assignedSeats = new HashMap<>();
                    entry.getValue().forEach(assignment -> assignedSeats.put(
                            seatKey(assignment.benchNumber(), assignment.seatNumber()), assignment));
                    List<BenchChart> benches = new ArrayList<>();
                    for (int benchNumber = 1; benchNumber <= hall.getBenches(); benchNumber++) {
                        Bench bench = new Bench(hall.getHallId(), benchNumber, hall.getSeatsPerBench());
                        List<SeatView> seatViews = new ArrayList<>();
                        for (int seatNumber = 1; seatNumber <= bench.seatsPerBench(); seatNumber++) {
                            SeatAssignment assignment = assignedSeats.get(seatKey(benchNumber, seatNumber));
                            seatViews.add(assignment == null
                                    ? new SeatView(seatNumber, "", "", "", "", "")
                                    : new SeatView(seatNumber, assignment.usn(), assignment.studentName(),
                                    assignment.branch(), assignment.examId(), assignment.subjectCode()));
                        }
                        benches.add(new BenchChart(bench.benchNumber(), seatViews));
                    }
                    return new HallChart(hall.getHallId(), hall.getBenches(),
                            hall.getSeatsPerBench(), benches);
                })
                .toList();
    }

    public List<SeatAssignment> attendanceSheet(LocalDate date, String session, String hallId) {
        if (date == null || session == null || session.isBlank()) {
            throw new InvalidInputException("A date and session are required for a report.");
        }
        return repository.findSeatAssignments(date, session.trim()).stream()
                .filter(assignment -> hallId == null || hallId.isBlank()
                        || assignment.hallId().equalsIgnoreCase(hallId.trim()))
                .sorted(Comparator.comparing(SeatAssignment::hallId, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(SeatAssignment::benchNumber)
                        .thenComparingInt(SeatAssignment::seatNumber))
                .toList();
    }

    public String attendanceCsv(LocalDate date, String session, String hallId) {
        List<List<String>> rows = attendanceSheet(date, session, hallId).stream()
                .map(assignment -> List.of(assignment.date().toString(), assignment.session(),
                        assignment.hallId(), String.valueOf(assignment.benchNumber()),
                        String.valueOf(assignment.seatNumber()), assignment.usn(),
                        assignment.studentName(), assignment.branch(), assignment.examId(),
                        assignment.subjectCode()))
                .toList();
        return CsvTable.write(ATTENDANCE_HEADERS, rows);
    }

    public String seatingCsv(LocalDate date, String session) {
        List<List<String>> rows = seatingChart(date, session).stream()
                .flatMap(hall -> hall.benchRows().stream()
                        .flatMap(bench -> bench.seats().stream()
                                .map(seat -> List.of(date.toString(), session, hall.hallId(),
                                        String.valueOf(bench.benchNumber()),
                                        String.valueOf(seat.seatNumber()), seat.usn(),
                                        seat.studentName(), seat.branch(), seat.examId(),
                                        seat.subjectCode()))))
                .toList();
        return CsvTable.write(ATTENDANCE_HEADERS, rows);
    }

    private String seatKey(int benchNumber, int seatNumber) {
        return benchNumber + ":" + seatNumber;
    }

    public record HallChart(
            String hallId,
            int benches,
            int seatsPerBench,
            List<BenchChart> benchRows) {
    }

    public record BenchChart(int benchNumber, List<SeatView> seats) {
    }

    public record SeatView(
            int seatNumber,
            String usn,
            String studentName,
            String branch,
            String examId,
            String subjectCode) {
    }
}
