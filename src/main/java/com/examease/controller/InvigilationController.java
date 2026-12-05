package com.examease.controller;

import com.examease.model.DutyAssignment;
import com.examease.service.InvigilationService;
import com.examease.service.InvigilationService.DutySummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/invigilation")
public class InvigilationController {
    private final InvigilationService invigilationService;

    public InvigilationController(InvigilationService invigilationService) {
        this.invigilationService = invigilationService;
    }

    @PostMapping("/assign")
    public List<DutyAssignment> assign(
            @RequestParam LocalDate date, @RequestParam String session) {
        return invigilationService.assignDuties(date, session);
    }

    @GetMapping
    public List<DutySummary> duties(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String session) {
        return invigilationService.listDuties(date, session);
    }
}
