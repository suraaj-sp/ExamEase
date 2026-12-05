package com.examease.service;

import com.examease.exception.DoubleBookingException;
import com.examease.exception.InvalidInputException;
import com.examease.model.DutyAssignment;
import com.examease.model.Exam;
import com.examease.model.Invigilator;
import com.examease.model.SeatAssignment;
import com.examease.repository.Repository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class InvigilationService {
    private final Repository repository;

    public InvigilationService(Repository repository) {
        this.repository = repository;
    }

    public List<DutyAssignment> assignDuties(LocalDate date, String session) {
        if (date == null || session == null || session.isBlank()) {
            throw new InvalidInputException("A date and session are required for invigilation.");
        }

        List<SeatAssignment> seats = repository.findSeatAssignments(date, session.trim());
        if (seats.isEmpty()) {
            throw new InvalidInputException("Allocate seats before assigning invigilators.");
        }

        Map<String, List<SeatAssignment>> seatsByHall = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (SeatAssignment seat : seats) {
            seatsByHall.computeIfAbsent(seat.hallId(), ignored -> new ArrayList<>()).add(seat);
        }
        Map<String, Exam> examsById = new HashMap<>();
        repository.findExams().forEach(exam -> examsById.put(exam.examId(), exam));
        List<Invigilator> invigilators = repository.findInvigilators();
        if (invigilators.isEmpty()) {
            throw new InvalidInputException(
                    "No eligible invigilators are available to supervise this session.");
        }

        Map<String, Integer> workloads = workloadExcluding(date, session);
        List<HallCandidates> halls = new ArrayList<>();
        for (Map.Entry<String, List<SeatAssignment>> entry : seatsByHall.entrySet()) {
            List<Exam> hallExams = entry.getValue().stream()
                    .map(SeatAssignment::examId)
                    .distinct()
                    .map(examsById::get)
                    .filter(exam -> exam != null)
                    .toList();
            List<Invigilator> eligible = invigilators.stream()
                    .filter(invigilator -> isEligible(invigilator, hallExams))
                    .sorted(Comparator.comparing(Invigilator::getId, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            if (eligible.isEmpty()) {
                throw new InvalidInputException(
                        "No eligible invigilator is available for hall " + entry.getKey()
                                + ": staff must not teach an exam subject or belong to its branch.");
            }
            halls.add(new HallCandidates(entry.getKey(), eligible));
        }
        halls.sort(Comparator.comparingInt((HallCandidates hall) -> hall.eligible().size())
                .thenComparing(HallCandidates::hallId, String.CASE_INSENSITIVE_ORDER));

        Set<String> assignedThisSession = new HashSet<>();
        List<DutyAssignment> duties = new ArrayList<>();
        for (HallCandidates hall : halls) {
            Invigilator chosen = hall.eligible().stream()
                    .filter(invigilator -> !assignedThisSession.contains(normalize(invigilator.getId())))
                    .min(Comparator.comparingInt((Invigilator invigilator) ->
                                    workloads.getOrDefault(normalize(invigilator.getId()), 0))
                            .thenComparing(Invigilator::getId, String.CASE_INSENSITIVE_ORDER))
                    .orElseThrow(() -> new InvalidInputException(
                            "No eligible invigilator remains for hall " + hall.hallId()
                                    + " without double-booking staff in the same session."));
            if (!assignedThisSession.add(normalize(chosen.getId()))) {
                throw new DoubleBookingException(
                        "Invigilator " + chosen.getId() + " was assigned to multiple halls.");
            }
            workloads.merge(normalize(chosen.getId()), 1, Integer::sum);
            duties.add(new DutyAssignment(date, session.trim(), hall.hallId(),
                    chosen.getId(), chosen.getName()));
        }

        repository.replaceDutyAssignments(date, session.trim(), duties);
        return duties;
    }

    public List<DutySummary> listDuties(LocalDate date, String session) {
        List<DutyAssignment> allDuties = repository.findDutyAssignments();
        Map<String, Integer> workloads = new HashMap<>();
        for (DutyAssignment duty : allDuties) {
            workloads.merge(normalize(duty.invigilatorId()), 1, Integer::sum);
        }
        return allDuties.stream()
                .filter(duty -> (date == null || duty.date().equals(date))
                        && (session == null || session.isBlank()
                        || duty.session().equalsIgnoreCase(session.trim())))
                .sorted(Comparator.comparing(DutyAssignment::date)
                        .thenComparing(DutyAssignment::session)
                        .thenComparing(DutyAssignment::hallId, String.CASE_INSENSITIVE_ORDER))
                .map(duty -> new DutySummary(duty.date(), duty.session(), duty.hallId(),
                        duty.invigilatorId(), duty.invigilatorName(),
                        workloads.getOrDefault(normalize(duty.invigilatorId()), 0)))
                .toList();
    }

    private Map<String, Integer> workloadExcluding(LocalDate date, String session) {
        Map<String, Integer> workloads = new HashMap<>();
        repository.findDutyAssignments().stream()
                .filter(duty -> !duty.date().equals(date)
                        || !duty.session().equalsIgnoreCase(session.trim()))
                .forEach(duty -> workloads.merge(normalize(duty.invigilatorId()), 1, Integer::sum));
        return workloads;
    }

    private boolean isEligible(Invigilator invigilator, List<Exam> exams) {
        for (Exam exam : exams) {
            if (invigilator.getDepartment().equalsIgnoreCase(exam.branch())
                    || invigilator.getSubjectCodes().stream()
                    .anyMatch(code -> code.equalsIgnoreCase(exam.subjectCode()))) {
                return false;
            }
        }
        return true;
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private record HallCandidates(String hallId, List<Invigilator> eligible) {
    }

    public record DutySummary(
            LocalDate date,
            String session,
            String hallId,
            String invigilatorId,
            String invigilatorName,
            int dutyCount) {
    }
}
