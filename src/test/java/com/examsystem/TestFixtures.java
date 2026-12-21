package com.examsystem;

import com.examsystem.exam.Exam;
import com.examsystem.exam.Question;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/** Shared builders so each test stays short and readable. */
public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TestFixtures() {
    }

    public static List<Question> questions() {
        return List.of(
                new Question("Q1", "First", "alpha", 2),
                new Question("Q2", "Second", "beta", 3),
                new Question("Q3", "Third", "gamma", 5));
    }

    /** Exam whose deadline is {@code offset} after the fixed clock time. */
    public static Exam examWithDeadline(String id, Duration offset) {
        return new Exam(id, "Exam " + id, questions(), NOW.plus(offset));
    }

    public static Exam openExam(String id) {
        return examWithDeadline(id, Duration.ofHours(1));
    }
}
