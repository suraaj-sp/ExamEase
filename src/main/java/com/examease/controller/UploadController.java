package com.examease.controller;

import com.examease.exception.InvalidInputException;
import com.examease.service.CsvImportService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin/upload")
public class UploadController {
    private final CsvImportService importService;

    public UploadController(CsvImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/{type}")
    public UploadResponse upload(
            @PathVariable String type, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new InvalidInputException("Choose a non-empty CSV file to upload.");
        }
        String csv;
        try {
            csv = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new InvalidInputException("Unable to read the uploaded CSV file.", exception);
        }

        String dataType = type.toLowerCase(Locale.ROOT);
        int count = switch (dataType) {
            case "students" -> importService.importStudents(csv);
            case "halls" -> importService.importHalls(csv);
            case "invigilators" -> importService.importInvigilators(csv);
            case "exams" -> importService.importExams(csv);
            default -> throw new InvalidInputException(
                    "Unsupported upload type. Choose students, halls, invigilators, or exams.");
        };
        return new UploadResponse(dataType, count, "Uploaded " + count + " " + dataType + ".");
    }

    public record UploadResponse(String type, int count, String message) {
    }
}
