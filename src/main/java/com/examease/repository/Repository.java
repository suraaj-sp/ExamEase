package com.examease.repository;

import com.examease.model.DutyAssignment;
import com.examease.model.Exam;
import com.examease.model.Hall;
import com.examease.model.Invigilator;
import com.examease.model.SeatAssignment;
import com.examease.model.Student;

import java.time.LocalDate;
import java.util.List;

public interface Repository {
    List<Student> findStudents();

    void saveStudents(List<Student> students);

    List<Hall> findHalls();

    void saveHalls(List<Hall> halls);

    List<Invigilator> findInvigilators();

    void saveInvigilators(List<Invigilator> invigilators);

    List<Exam> findExams();

    void saveExams(List<Exam> exams);

    List<SeatAssignment> findSeatAssignments();

    List<SeatAssignment> findSeatAssignments(LocalDate date, String session);

    void replaceSeatAssignments(LocalDate date, String session, List<SeatAssignment> assignments);

    void clearSeatAssignments();

    List<DutyAssignment> findDutyAssignments();

    List<DutyAssignment> findDutyAssignments(LocalDate date, String session);

    void replaceDutyAssignments(LocalDate date, String session, List<DutyAssignment> assignments);

    void clearDutyAssignments();

    void clearAllData();
}
