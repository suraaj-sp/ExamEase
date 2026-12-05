package com.examease.controller;

import com.examease.model.Hall;
import com.examease.model.SeatAssignment;
import com.examease.repository.Repository;
import com.examease.service.AllocationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AllocationController {
    private final Repository repository;
    private final AllocationService allocationService;

    public AllocationController(Repository repository, AllocationService allocationService) {
        this.repository = repository;
        this.allocationService = allocationService;
    }

    @GetMapping("/halls")
    public List<Hall> halls() {
        return repository.findHalls();
    }

    @GetMapping("/allocations")
    public List<SeatAssignment> allocations(
            @RequestParam LocalDate date, @RequestParam String session) {
        return repository.findSeatAssignments(date, session);
    }

    @PostMapping("/allocations")
    public List<SeatAssignment> allocate(
            @RequestParam LocalDate date, @RequestParam String session) {
        return allocationService.allocate(date, session);
    }

    @PutMapping("/halls/{hallId}/availability")
    public List<SeatAssignment> updateAvailability(
            @PathVariable String hallId,
            @RequestParam boolean available,
            @RequestParam LocalDate date,
            @RequestParam String session) {
        return allocationService.setHallAvailabilityAndReallocate(
                hallId, available, date, session);
    }
}
