package com.examease.rules;

import com.examease.model.Student;

public interface SeatingRule {
    boolean studentsConflict(Student first, Student second);
}
