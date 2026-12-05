package com.examease.rules;

import com.examease.model.Student;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class BranchRule implements SeatingRule {
    @Override
    public boolean studentsConflict(Student first, Student second) {
        return first.getBranch().trim().toLowerCase(Locale.ROOT)
                .equals(second.getBranch().trim().toLowerCase(Locale.ROOT));
    }
}
