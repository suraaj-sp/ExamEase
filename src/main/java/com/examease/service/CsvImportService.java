package com.examease.service;

import com.examease.exception.InvalidInputException;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.Invigilator;
import com.examease.model.Student;
import com.examease.repository.Repository;
import com.examease.util.CsvTable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CsvImportService {
    private final Repository repository;

    public CsvImportService(Repository repository) {
        this.repository = repository;
    }

    public int importStudents(String csv) {
        List<Map<String, String>> rows = parse(csv, "students",
                List.of("usn", "name", "branch", "subjectcodes"));
        Set<String> identifiers = new HashSet<>();
        List<Student> students = rows.stream().map(row -> {
            String usn = required(row, "usn");
            unique(identifiers, usn, "USN");
            return new Student(usn, required(row, "name"), required(row, "branch"),
                    subjectCodes(row, "subjectcodes"));
        }).toList();
        repository.saveStudents(students);
        repository.clearSeatAssignments();
        repository.clearDutyAssignments();
        return students.size();
    }

    public int importHalls(String csv) {
        List<Map<String, String>> rows = parse(csv, "halls",
                List.of("hallid", "benches", "seatsperbench", "available"));
        Set<String> identifiers = new HashSet<>();
        List<Hall> halls = rows.stream().map(row -> {
            String hallId = required(row, "hallid");
            unique(identifiers, hallId, "hall ID");
            int benches = positiveInteger(row, "benches");
            int seatsPerBench = positiveInteger(row, "seatsperbench");
            try {
                Math.multiplyExact(benches, seatsPerBench);
            } catch (ArithmeticException exception) {
                throw new InvalidInputException("Hall capacity is too large to represent.", exception);
            }
            boolean available = parseBoolean(row, "available");
            return new Hall(hallId, benches, seatsPerBench, available);
        }).toList();
        repository.saveHalls(halls);
        repository.clearSeatAssignments();
        repository.clearDutyAssignments();
        return halls.size();
    }

    public int importInvigilators(String csv) {
        List<Map<String, String>> rows = parse(csv, "invigilators",
                List.of("id", "name", "department", "subjectcodes"));
        Set<String> identifiers = new HashSet<>();
        List<Invigilator> invigilators = rows.stream().map(row -> {
            String id = required(row, "id");
            unique(identifiers, id, "invigilator ID");
            return new Invigilator(id, required(row, "name"), required(row, "department"),
                    subjectCodes(row, "subjectcodes"));
        }).toList();
        repository.saveInvigilators(invigilators);
        repository.clearDutyAssignments();
        return invigilators.size();
    }

    public int importExams(String csv) {
        List<Map<String, String>> rows = parse(csv, "exams",
                List.of("examid", "subjectcode", "branch", "date", "session"));
        Set<String> identifiers = new HashSet<>();
        List<Exam> exams = rows.stream().map(row -> {
            String examId = required(row, "examid");
            unique(identifiers, examId, "exam ID");
            String dateValue = required(row, "date");
            LocalDate date;
            try {
                date = LocalDate.parse(dateValue);
            } catch (DateTimeParseException exception) {
                throw new InvalidInputException(
                        "Exam date '" + dateValue + "' must use YYYY-MM-DD format.", exception);
            }
            return new Exam(examId, required(row, "subjectcode"), required(row, "branch"),
                    date, required(row, "session"));
        }).toList();
        repository.saveExams(exams);
        repository.clearSeatAssignments();
        repository.clearDutyAssignments();
        return exams.size();
    }

    private List<Map<String, String>> parse(String csv, String label, List<String> requiredHeaders) {
        CsvTable.Table table = CsvTable.parseTable(csv);
        if (!table.headers().containsAll(requiredHeaders)) {
            Set<String> missing = new HashSet<>(requiredHeaders);
            missing.removeAll(table.headers());
            throw new InvalidInputException(
                    "The " + label + " CSV is missing required columns: "
                            + String.join(", ", missing) + ".");
        }
        if (table.rows().isEmpty()) {
            throw new InvalidInputException("The " + label + " CSV must contain at least one data row.");
        }
        return table.rows();
    }

    private String required(Map<String, String> row, String field) {
        String value = row.get(field);
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("CSV field '" + field + "' is required.");
        }
        return value.trim();
    }

    private List<String> subjectCodes(Map<String, String> row, String field) {
        String value = required(row, field);
        List<String> codes = List.of(value.split(";")).stream()
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .map(code -> code.toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            throw new InvalidInputException("CSV field '" + field + "' must contain a subject code.");
        }
        return codes;
    }

    private int positiveInteger(Map<String, String> row, String field) {
        String value = required(row, field);
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new InvalidInputException("CSV field '" + field + "' must be greater than zero.");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new InvalidInputException("CSV field '" + field + "' must be a whole number.", exception);
        }
    }

    private boolean parseBoolean(Map<String, String> row, String field) {
        String value = required(row, field);
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new InvalidInputException(
                "CSV field '" + field + "' must be either true or false.");
    }

    private void unique(Set<String> identifiers, String value, String label) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (!identifiers.add(normalized)) {
            throw new InvalidInputException("Duplicate " + label + ": " + value + ".");
        }
    }
}
