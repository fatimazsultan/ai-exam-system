package com.examsystem.student;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Student management module: registration and lookup (thread-safe). */
public class StudentService {

    private final Map<String, Student> students = new ConcurrentHashMap<>();

    public void register(Student student) {
        if (students.putIfAbsent(student.id(), student) != null) {
            throw new IllegalArgumentException(
                    "Student already registered: " + student.id());
        }
    }

    public Optional<Student> find(String studentId) {
        return Optional.ofNullable(students.get(studentId));
    }

    public boolean exists(String studentId) {
        return students.containsKey(studentId);
    }

    public int count() {
        return students.size();
    }
}
