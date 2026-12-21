package com.examsystem;

import com.examsystem.exam.Exam;
import com.examsystem.exam.Question;
import com.examsystem.result.ExactMatchEvaluator;
import com.examsystem.student.Student;
import com.examsystem.submission.SubmissionException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Demo: 20 students submit concurrently, each trying twice at the same time. */
public final class Main {

    private static final String EXAM_ID = "EXAM-1";
    private static final int STUDENTS = 20;
    private static final int PRODUCER_THREADS = 8;

    private Main() {
    }

    public static void main(String[] args) throws InterruptedException {
        Clock clock = Clock.systemUTC();
        AtomicInteger rejected = new AtomicInteger();
        ExamSystem system = new ExamSystem(clock, new ExactMatchEvaluator());

        try {
            setUpExamAndStudents(system, clock);
            submitConcurrently(system, rejected);
        } finally {
            system.close(); // drains the queue and waits for every evaluation
        }

        System.out.println(system.results().generateReport(EXAM_ID));
        System.out.println("Rejected duplicate submissions: " + rejected.get());
        System.out.println("Failed evaluations: " + system.failedEvaluations());
    }

    private static void setUpExamAndStudents(ExamSystem system, Clock clock) {
        system.exams().createExam(new Exam(EXAM_ID, "Software Construction Final",
                List.of(new Question("Q1", "Keyword for constants in Java?", "final", 2),
                        new Question("Q2", "Interface for explicit locking?", "Lock", 3),
                        new Question("Q3", "Producers and consumers share a ...", "queue", 5)),
                clock.instant().plus(Duration.ofHours(1))));

        for (int i = 1; i <= STUDENTS; i++) {
            system.students().register(
                    new Student("S" + i, "Student " + i, "s" + i + "@giki.edu.pk"));
        }
    }

    private static void submitConcurrently(ExamSystem system, AtomicInteger rejected)
            throws InterruptedException {
        ExecutorService producers = Executors.newFixedThreadPool(PRODUCER_THREADS);
        for (int i = 1; i <= STUDENTS; i++) {
            String studentId = "S" + i;
            Map<String, String> answers = Map.of(
                    "Q1", "final",
                    "Q2", i % 2 == 0 ? "Lock" : "wrong",
                    "Q3", i % 3 == 0 ? "queue" : "stack");
            // Two simultaneous attempts per student: only one may be accepted.
            for (int attempt = 0; attempt < 2; attempt++) {
                producers.execute(() -> trySubmit(system, studentId, answers, rejected));
            }
        }
        producers.shutdown();
        producers.awaitTermination(1, TimeUnit.MINUTES);
    }

    private static void trySubmit(ExamSystem system, String studentId,
                                  Map<String, String> answers, AtomicInteger rejected) {
        try {
            system.submissions().submit(studentId, EXAM_ID, answers);
        } catch (SubmissionException e) {
            rejected.incrementAndGet();
        }
    }
}
