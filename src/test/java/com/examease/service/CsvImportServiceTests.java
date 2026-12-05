package com.examease.service;

import com.examease.exception.InvalidInputException;
import com.examease.repository.CsvRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvImportServiceTests {
    @TempDir
    Path dataDirectory;

    private CsvRepository repository;
    private CsvImportService importService;

    @BeforeEach
    void setUp() {
        repository = new CsvRepository(dataDirectory.toString());
        importService = new CsvImportService(repository);
    }

    @Test
    void importsQuotedNamesAndPersistsStudents() {
        String csv = """
                usn,name,branch,subjectCodes
                CS001,"Asha, Rao",CSE,CS101;MA101
                """;

        assertEquals(1, importService.importStudents(csv));
        assertEquals("Asha, Rao", repository.findStudents().get(0).getName());
    }

    @Test
    void rejectsDuplicateStudentUsnsWithoutSavingPartialData() {
        String csv = """
                usn,name,branch,subjectCodes
                CS001,Asha,CSE,CS101
                cs001,Arun,CSE,CS101
                """;

        assertThrows(InvalidInputException.class, () -> importService.importStudents(csv));
        assertEquals(0, repository.findStudents().size());
    }

    @Test
    void rejectsNonPositiveHallCapacity() {
        String csv = """
                hallId,benches,seatsPerBench,available
                H1,0,2,true
                """;

        assertThrows(InvalidInputException.class, () -> importService.importHalls(csv));
        assertEquals(0, repository.findHalls().size());
    }
}
