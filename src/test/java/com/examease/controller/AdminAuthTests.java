package com.examease.controller;

import com.examease.model.DutyAssignment;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.Invigilator;
import com.examease.model.SeatAssignment;
import com.examease.model.Student;
import com.examease.repository.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "examease.admin-password=test-only-password",
        "examease.data-dir=target/test-data/admin-auth"
})
@AutoConfigureMockMvc
class AdminAuthTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Repository repository;

    @BeforeEach
    void clearTestData() {
        repository.clearAllData();
    }

    @Test
    void protectsAdminEndpointsAndUsesConsistentJsonErrors() throws Exception {
        mockMvc.perform(get("/api/admin/halls"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(
                        "Admin login is required for this action."));
    }

    @Test
    void acceptsConfiguredPasswordAndOpensAdminSession() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-only-password\"}"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mockMvc.perform(get("/api/admin/halls").session(session))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void rejectsIncorrectPassword() throws Exception {
        repository.saveStudents(List.of(new Student("TEST001", "Test Student", "CSE",
                List.of("CS101"))));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"incorrect\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        assertEquals(1, repository.findStudents().size());
    }

    @Test
    void successfulLoginClearsPreviousWorkspaceData() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 10);
        repository.saveStudents(List.of(new Student("TEST001", "Test Student", "CSE",
                List.of("CS101"))));
        repository.saveHalls(List.of(new Hall("H1", 1, 2, true)));
        repository.saveInvigilators(List.of(new Invigilator("I1", "Test Invigilator", "ADMIN",
                List.of("MA101"))));
        repository.saveExams(List.of(new Exam("EX1", "CS101", "CSE", date, "Morning")));
        repository.replaceSeatAssignments(date, "Morning", List.of(new SeatAssignment(
                "TEST001", "Test Student", "CSE", "EX1", "CS101", date, "Morning",
                "H1", 1, 1)));
        repository.replaceDutyAssignments(date, "Morning", List.of(new DutyAssignment(
                date, "Morning", "H1", "I1", "Test Invigilator")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-only-password\"}"))
                .andExpect(status().isOk());

        assertAll(
                () -> assertTrue(repository.findStudents().isEmpty()),
                () -> assertTrue(repository.findHalls().isEmpty()),
                () -> assertTrue(repository.findInvigilators().isEmpty()),
                () -> assertTrue(repository.findExams().isEmpty()),
                () -> assertTrue(repository.findSeatAssignments().isEmpty()),
                () -> assertTrue(repository.findDutyAssignments().isEmpty()));
    }
}
