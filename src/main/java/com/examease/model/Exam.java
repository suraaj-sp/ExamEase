package com.examease.model;

import java.time.LocalDate;

public record Exam(
        String examId,
        String subjectCode,
        String branch,
        LocalDate date,
        String session) {
}
