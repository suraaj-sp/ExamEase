package com.examease.model;

import java.util.List;

public class Student extends Person {
    private final String branch;
    private final List<String> subjectCodes;

    public Student(String usn, String name, String branch, List<String> subjectCodes) {
        super(usn, name);
        this.branch = branch;
        this.subjectCodes = List.copyOf(subjectCodes);
    }

    public String getUsn() {
        return getId();
    }

    public String getBranch() {
        return branch;
    }

    public List<String> getSubjectCodes() {
        return subjectCodes;
    }
}
