package com.examsystem.student;

import com.examsystem.common.Validate;

/** Immutable student record. */
public record Student(String id, String name, String email) {

    public Student {
        Validate.requireText(id, "Student id");
        Validate.requireText(name, "Student name");
        Validate.requireText(email, "Student email");
    }
}
