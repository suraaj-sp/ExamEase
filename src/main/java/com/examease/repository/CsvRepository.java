package com.examease.repository;

import com.examease.model.DutyAssignment;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.Invigilator;
import com.examease.model.SeatAssignment;
import com.examease.model.Student;
import com.examease.util.CsvTable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CsvRepository implements Repository {
    private static final List<String> STUDENT_HEADERS =
            List.of("usn", "name", "branch", "subjectCodes");
    private static final List<String> HALL_HEADERS =
            List.of("hallId", "benches", "seatsPerBench", "available");
    private static final List<String> INVIGILATOR_HEADERS =
            List.of("id", "name", "department", "subjectCodes");
    private static final List<String> EXAM_HEADERS =
            List.of("examId", "subjectCode", "branch", "date", "session");
    private static final List<String> SEAT_HEADERS =
            List.of("usn", "studentName", "branch", "examId", "subjectCode",
                    "date", "session", "hallId", "benchNumber", "seatNumber");
    private static final List<String> DUTY_HEADERS =
            List.of("date", "session", "hallId", "invigilatorId", "invigilatorName");

    private final Path dataDirectory;

    public CsvRepository(@Value("${examease.data-dir:./data}") String dataDirectory) {
        this.dataDirectory = Path.of(dataDirectory);
    }

    @Override
    public synchronized List<Student> findStudents() {
        return read("students.csv", STUDENT_HEADERS).stream()
                .map(row -> new Student(value(row, "usn"), value(row, "name"),
                        value(row, "branch"), splitCodes(value(row, "subjectCodes"))))
                .toList();
    }

    @Override
    public synchronized void saveStudents(List<Student> students) {
        List<List<String>> rows = students.stream()
                .map(student -> List.of(student.getUsn(), student.getName(), student.getBranch(),
                        String.join(";", student.getSubjectCodes())))
                .toList();
        write("students.csv", STUDENT_HEADERS, rows);
    }

    @Override
    public synchronized List<Hall> findHalls() {
        return read("halls.csv", HALL_HEADERS).stream()
                .map(row -> new Hall(value(row, "hallid"), integer(row, "benches"),
                        integer(row, "seatsperbench"), booleanValue(row, "available")))
                .toList();
    }

    @Override
    public synchronized void saveHalls(List<Hall> halls) {
        List<List<String>> rows = halls.stream()
                .map(hall -> List.of(hall.getHallId(), String.valueOf(hall.getBenches()),
                        String.valueOf(hall.getSeatsPerBench()), String.valueOf(hall.isAvailable())))
                .toList();
        write("halls.csv", HALL_HEADERS, rows);
    }

    @Override
    public synchronized List<Invigilator> findInvigilators() {
        return read("invigilators.csv", INVIGILATOR_HEADERS).stream()
                .map(row -> new Invigilator(value(row, "id"), value(row, "name"),
                        value(row, "department"), splitCodes(value(row, "subjectcodes"))))
                .toList();
    }

    @Override
    public synchronized void saveInvigilators(List<Invigilator> invigilators) {
        List<List<String>> rows = invigilators.stream()
                .map(invigilator -> List.of(invigilator.getId(), invigilator.getName(),
                        invigilator.getDepartment(), String.join(";", invigilator.getSubjectCodes())))
                .toList();
        write("invigilators.csv", INVIGILATOR_HEADERS, rows);
    }

    @Override
    public synchronized List<Exam> findExams() {
        return read("exams.csv", EXAM_HEADERS).stream()
                .map(row -> new Exam(value(row, "examid"), value(row, "subjectcode"),
                        value(row, "branch"), LocalDate.parse(value(row, "date")),
                        value(row, "session")))
                .toList();
    }

    @Override
    public synchronized void saveExams(List<Exam> exams) {
        List<List<String>> rows = exams.stream()
                .map(exam -> List.of(exam.examId(), exam.subjectCode(), exam.branch(),
                        exam.date().toString(), exam.session()))
                .toList();
        write("exams.csv", EXAM_HEADERS, rows);
    }

    @Override
    public synchronized List<SeatAssignment> findSeatAssignments() {
        return read("allocations.csv", SEAT_HEADERS).stream()
                .map(this::seatAssignment)
                .toList();
    }

    @Override
    public synchronized List<SeatAssignment> findSeatAssignments(LocalDate date, String session) {
        return findSeatAssignments().stream()
                .filter(assignment -> assignment.date().equals(date)
                        && sameSession(assignment.session(), session))
                .toList();
    }

    @Override
    public synchronized void replaceSeatAssignments(
            LocalDate date, String session, List<SeatAssignment> assignments) {
        List<SeatAssignment> updated = new ArrayList<>(findSeatAssignments().stream()
                .filter(existing -> !existing.date().equals(date)
                        || !sameSession(existing.session(), session))
                .toList());
        updated.addAll(assignments);
        List<List<String>> rows = updated.stream()
                .map(this::seatValues)
                .toList();
        write("allocations.csv", SEAT_HEADERS, rows);
    }

    @Override
    public synchronized void clearSeatAssignments() {
        write("allocations.csv", SEAT_HEADERS, List.of());
    }

    @Override
    public synchronized List<DutyAssignment> findDutyAssignments() {
        return read("duties.csv", DUTY_HEADERS).stream()
                .map(row -> new DutyAssignment(LocalDate.parse(value(row, "date")),
                        value(row, "session"), value(row, "hallid"),
                        value(row, "invigilatorid"), value(row, "invigilatorname")))
                .toList();
    }

    @Override
    public synchronized List<DutyAssignment> findDutyAssignments(LocalDate date, String session) {
        return findDutyAssignments().stream()
                .filter(duty -> duty.date().equals(date) && sameSession(duty.session(), session))
                .toList();
    }

    @Override
    public synchronized void replaceDutyAssignments(
            LocalDate date, String session, List<DutyAssignment> assignments) {
        List<DutyAssignment> updated = new ArrayList<>(findDutyAssignments().stream()
                .filter(existing -> !existing.date().equals(date)
                        || !sameSession(existing.session(), session))
                .toList());
        updated.addAll(assignments);
        List<List<String>> rows = updated.stream()
                .map(duty -> List.of(duty.date().toString(), duty.session(), duty.hallId(),
                        duty.invigilatorId(), duty.invigilatorName()))
                .toList();
        write("duties.csv", DUTY_HEADERS, rows);
    }

    @Override
    public synchronized void clearDutyAssignments() {
        write("duties.csv", DUTY_HEADERS, List.of());
    }

    @Override
    public synchronized void clearAllData() {
        saveStudents(List.of());
        saveHalls(List.of());
        saveInvigilators(List.of());
        saveExams(List.of());
        clearSeatAssignments();
        clearDutyAssignments();
    }

    private List<Map<String, String>> read(String filename, List<String> headers) {
        Path file = dataDirectory.resolve(filename);
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            CsvTable.Table table = CsvTable.parseTable(Files.readString(file));
            for (String header : headers) {
                if (!table.headers().contains(header.toLowerCase())) {
                    throw new IllegalStateException(
                            "Data file " + filename + " is missing the " + header + " column.");
                }
            }
            return table.rows();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read data file " + filename + ".", exception);
        }
    }

    private void write(String filename, List<String> headers, List<List<String>> rows) {
        Path destination = dataDirectory.resolve(filename);
        Path temporary = dataDirectory.resolve(filename + ".tmp");
        try {
            Files.createDirectories(dataDirectory);
            Files.writeString(temporary, CsvTable.write(headers, rows));
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save data file " + filename + ".", exception);
        }
    }

    private SeatAssignment seatAssignment(Map<String, String> row) {
        return new SeatAssignment(value(row, "usn"), value(row, "studentname"),
                value(row, "branch"), value(row, "examid"), value(row, "subjectcode"),
                LocalDate.parse(value(row, "date")), value(row, "session"),
                value(row, "hallid"), integer(row, "benchnumber"), integer(row, "seatnumber"));
    }

    private List<String> seatValues(SeatAssignment assignment) {
        return List.of(assignment.usn(), assignment.studentName(), assignment.branch(),
                assignment.examId(), assignment.subjectCode(), assignment.date().toString(),
                assignment.session(), assignment.hallId(), String.valueOf(assignment.benchNumber()),
                String.valueOf(assignment.seatNumber()));
    }

    private String value(Map<String, String> row, String name) {
        return row.get(name.toLowerCase());
    }

    private int integer(Map<String, String> row, String name) {
        return Integer.parseInt(value(row, name));
    }

    private boolean booleanValue(Map<String, String> row, String name) {
        String value = value(row, name);
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalStateException("Data file contains an invalid " + name + " value.");
    }

    private List<String> splitCodes(String codes) {
        return List.of(codes.split(";")).stream()
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .collect(Collectors.toList());
    }

    private boolean sameSession(String first, String second) {
        return first.equalsIgnoreCase(second);
    }
}
