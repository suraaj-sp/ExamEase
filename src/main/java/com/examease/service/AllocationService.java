package com.examease.service;

import com.examease.exception.CapacityOverflowException;
import com.examease.exception.InvalidInputException;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.SeatAssignment;
import com.examease.model.Student;
import com.examease.repository.Repository;
import com.examease.rules.SeatingRule;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class AllocationService {
    private final Repository repository;
    private final List<SeatingRule> seatingRules;

    public AllocationService(Repository repository, List<SeatingRule> seatingRules) {
        this.repository = repository;
        this.seatingRules = List.copyOf(seatingRules);
    }

    public List<SeatAssignment> allocate(LocalDate date, String session) {
        if (date == null || session == null || session.isBlank()) {
            throw new InvalidInputException("A date and session are required for allocation.");
        }

        List<Exam> exams = repository.findExams().stream()
                .filter(exam -> exam.date().equals(date)
                        && exam.session().equalsIgnoreCase(session.trim()))
                .toList();
        if (exams.isEmpty()) {
            throw new InvalidInputException("No exams are scheduled for that date and session.");
        }

        List<StudentExam> students = matchStudents(exams, repository.findStudents());
        if (students.isEmpty()) {
            throw new InvalidInputException("No students match the exams for that date and session.");
        }

        List<Hall> halls = repository.findHalls().stream()
                .filter(Hall::isAvailable)
                .toList();
        List<SeatSlot> seats = createSeatSlots(halls);
        if (seats.size() < students.size()) {
            throw new CapacityOverflowException(
                    "Not enough seats: " + students.size() + " students need seats, but only "
                            + seats.size() + " seats are available.");
        }

        List<StudentExam> orderedStudents = roundRobinByBranch(students);
        List<SeatAssignment> assignments = placeStudents(orderedStudents, seats);
        if (assignments.size() != students.size()) {
            throw new CapacityOverflowException(
                    "Could not seat all " + students.size()
                            + " students while following the branch and consecutive-USN spacing rules.");
        }

        repository.replaceSeatAssignments(date, session.trim(), assignments);
        return assignments;
    }

    public List<SeatAssignment> setHallAvailabilityAndReallocate(
            String hallId, boolean available, LocalDate date, String session) {
        List<Hall> existingHalls = repository.findHalls();
        boolean hallExists = existingHalls.stream()
                .filter(hall -> hall.getHallId().equalsIgnoreCase(hallId))
                .findAny()
                .isPresent();
        if (!hallExists) {
            throw new InvalidInputException("Unknown hall ID: " + hallId + ".");
        }
        List<Hall> updatedHalls = existingHalls.stream()
                .map(hall -> hall.getHallId().equalsIgnoreCase(hallId)
                        ? hall.withAvailability(available) : hall)
                .toList();
        repository.saveHalls(updatedHalls);
        try {
            return allocate(date, session);
        } catch (RuntimeException exception) {
            try {
                repository.saveHalls(existingHalls);
            } catch (RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
    }

    private List<StudentExam> matchStudents(List<Exam> exams, List<Student> students) {
        List<StudentExam> matches = new ArrayList<>();
        for (Student student : students) {
            List<Exam> matchingExams = exams.stream()
                    .filter(exam -> exam.branch().equalsIgnoreCase(student.getBranch())
                            && student.getSubjectCodes().stream()
                            .anyMatch(code -> code.equalsIgnoreCase(exam.subjectCode())))
                    .toList();
            if (matchingExams.size() > 1) {
                throw new InvalidInputException(
                        "Student " + student.getUsn()
                                + " matches more than one exam in the selected session.");
            }
            if (!matchingExams.isEmpty()) {
                matches.add(new StudentExam(student, matchingExams.get(0)));
            }
        }
        return matches;
    }

    private List<SeatSlot> createSeatSlots(List<Hall> halls) {
        List<SeatSlot> seats = new ArrayList<>();
        for (Hall hall : halls) {
            for (int bench = 1; bench <= hall.getBenches(); bench++) {
                for (int seat = 1; seat <= hall.getSeatsPerBench(); seat++) {
                    seats.add(new SeatSlot(hall.getHallId(), bench, seat));
                }
            }
        }
        return seats;
    }

    private List<StudentExam> roundRobinByBranch(List<StudentExam> students) {
        Map<String, List<StudentExam>> branches = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (StudentExam student : students) {
            branches.computeIfAbsent(student.student().getBranch(), ignored -> new ArrayList<>())
                    .add(student);
        }
        branches.values().forEach(branch -> branch.sort(
                Comparator.comparing(item -> item.student().getUsn(), String.CASE_INSENSITIVE_ORDER)));

        List<StudentExam> ordered = new ArrayList<>(students.size());
        int index = 0;
        boolean foundStudents;
        do {
            foundStudents = false;
            for (List<StudentExam> branch : branches.values()) {
                if (index < branch.size()) {
                    ordered.add(branch.get(index));
                    foundStudents = true;
                }
            }
            index++;
        } while (foundStudents);
        return ordered;
    }

    private List<SeatAssignment> placeStudents(
            List<StudentExam> students, List<SeatSlot> seats) {
        List<PlacedStudent> placed = new ArrayList<>();
        for (StudentExam student : students) {
            SeatSlot slot = seats.stream()
                    .filter(candidate -> !isOccupied(candidate, placed))
                    .filter(candidate -> isCompatible(student.student(), candidate, placed))
                    .findFirst()
                    .orElse(null);
            if (slot == null) {
                placed.clear();
                if (!searchPlacement(students, seats, 0, placed)) {
                    return List.of();
                }
                break;
            }
            placed.add(new PlacedStudent(student, slot));
        }

        return placed.stream()
                .map(placedStudent -> new SeatAssignment(
                        placedStudent.studentExam().student().getUsn(),
                        placedStudent.studentExam().student().getName(),
                        placedStudent.studentExam().student().getBranch(),
                        placedStudent.studentExam().exam().examId(),
                        placedStudent.studentExam().exam().subjectCode(),
                        placedStudent.studentExam().exam().date(),
                        placedStudent.studentExam().exam().session(),
                        placedStudent.seatSlot().hallId(),
                        placedStudent.seatSlot().benchNumber(),
                        placedStudent.seatSlot().seatNumber()))
                .toList();
    }

    private boolean searchPlacement(
            List<StudentExam> students,
            List<SeatSlot> seats,
            int studentIndex,
            List<PlacedStudent> placed) {
        if (studentIndex == students.size()) {
            return true;
        }
        if (!hasEnoughRemainingCapacity(students, seats, studentIndex, placed)) {
            return false;
        }

        StudentExam nextStudent = students.get(studentIndex);
        for (SeatSlot seat : seats) {
            if (isOccupied(seat, placed)
                    || !isCompatible(nextStudent.student(), seat, placed)) {
                continue;
            }
            placed.add(new PlacedStudent(nextStudent, seat));
            if (searchPlacement(students, seats, studentIndex + 1, placed)) {
                return true;
            }
            placed.remove(placed.size() - 1);
        }
        return false;
    }

    private boolean hasEnoughRemainingCapacity(
            List<StudentExam> students,
            List<SeatSlot> seats,
            int studentIndex,
            List<PlacedStudent> placed) {
        int remainingStudents = students.size() - studentIndex;
        long remainingSeats = seats.size() - placed.size();
        if (remainingSeats < remainingStudents) {
            return false;
        }

        Map<String, Integer> remainingByBranch = new HashMap<>();
        for (int index = studentIndex; index < students.size(); index++) {
            String branch = normalize(students.get(index).student().getBranch());
            remainingByBranch.merge(branch, 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> branchEntry : remainingByBranch.entrySet()) {
            Set<String> occupiedBenches = new HashSet<>();
            for (PlacedStudent existing : placed) {
                if (normalize(existing.studentExam().student().getBranch())
                        .equals(branchEntry.getKey())) {
                    occupiedBenches.add(benchKey(existing.seatSlot()));
                }
            }
            Set<String> possibleBenches = new HashSet<>();
            for (SeatSlot seat : seats) {
                if (!isOccupied(seat, placed)
                        && !occupiedBenches.contains(benchKey(seat))) {
                    possibleBenches.add(benchKey(seat));
                }
            }
            if (possibleBenches.size() < branchEntry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private boolean isOccupied(SeatSlot slot, List<PlacedStudent> placed) {
        return placed.stream().anyMatch(existing -> existing.seatSlot().equals(slot));
    }

    private boolean isCompatible(Student candidate, SeatSlot seat, List<PlacedStudent> placed) {
        for (PlacedStudent existing : placed) {
            if (!existing.seatSlot().hallId().equalsIgnoreCase(seat.hallId())) {
                continue;
            }
            boolean adjacent = existing.seatSlot().benchNumber() == seat.benchNumber()
                    || (existing.seatSlot().seatNumber() == seat.seatNumber()
                    && Math.abs(existing.seatSlot().benchNumber() - seat.benchNumber()) == 1);
            if (adjacent && studentsConflict(candidate, existing.studentExam().student())) {
                return false;
            }
        }
        return true;
    }

    private boolean studentsConflict(Student first, Student second) {
        return seatingRules.stream().anyMatch(rule -> rule.studentsConflict(first, second));
    }

    private String benchKey(SeatSlot slot) {
        return slot.hallId().toLowerCase(Locale.ROOT) + ":" + slot.benchNumber();
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private record StudentExam(Student student, Exam exam) {
    }

    private record SeatSlot(String hallId, int benchNumber, int seatNumber) {
    }

    private record PlacedStudent(StudentExam studentExam, SeatSlot seatSlot) {
    }
}
