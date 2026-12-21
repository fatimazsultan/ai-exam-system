package com.examsystem.exam;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Exam management module: exam sessions and deadline control. */
public class ExamService {

    private final Map<String, Exam> exams = new ConcurrentHashMap<>();
    private final Clock clock;

    public ExamService(Clock clock) {
        this.clock = clock;
    }

    public void createExam(Exam exam) {
        if (exams.putIfAbsent(exam.id(), exam) != null) {
            throw new IllegalArgumentException("Exam already exists: " + exam.id());
        }
    }

    public Optional<Exam> find(String examId) {
        return Optional.ofNullable(exams.get(examId));
    }

    /** An exam accepts submissions strictly before its deadline. */
    public boolean isOpen(Exam exam) {
        return clock.instant().isBefore(exam.deadline());
    }
}
