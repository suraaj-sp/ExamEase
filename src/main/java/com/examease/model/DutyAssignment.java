package com.examease.model;

import java.time.LocalDate;

public record DutyAssignment(
        LocalDate date,
        String session,
        String hallId,
        String invigilatorId,
        String invigilatorName) {
}
