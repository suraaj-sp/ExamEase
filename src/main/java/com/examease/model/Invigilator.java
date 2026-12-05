package com.examease.model;

import java.util.List;

public class Invigilator extends Person {
    private final String department;
    private final List<String> subjectCodes;

    public Invigilator(String id, String name, String department, List<String> subjectCodes) {
        super(id, name);
        this.department = department;
        this.subjectCodes = List.copyOf(subjectCodes);
    }

    public String getDepartment() {
        return department;
    }

    public List<String> getSubjectCodes() {
        return subjectCodes;
    }
}
