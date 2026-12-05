package com.examease.model;

import java.time.LocalDate;

public record SeatAssignment(
        String usn,
        String studentName,
        String branch,
        String examId,
        String subjectCode,
        LocalDate date,
        String session,
        String hallId,
        int benchNumber,
        int seatNumber) {
}
