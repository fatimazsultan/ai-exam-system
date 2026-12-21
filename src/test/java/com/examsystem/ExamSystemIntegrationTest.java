package com.examsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examsystem.exam.Exam;
import com.examsystem.result.ExactMatchEvaluator;
import com.examsystem.result.Result;
import com.examsystem.student.Student;
import com.examsystem.submission.DeadlineExceededException;
import com.examsystem.submission.DuplicateSubmissionException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** End-to-end: concurrent producers, queue, worker pool, async evaluation, results. */
class ExamSystemIntegrationTest {

    private static final int STUDENTS = 100;

    @Test
    void shouldProcessManyConcurrentSubmissionsWithAccurateResults() throws Exception {
        AtomicInteger duplicates = new AtomicInteger();
        ExamSystem system = new ExamSystem(TestFixtures.CLOCK, new ExactMatchEvaluator());
        system.exams().createExam(TestFixtures.openExam("E1"));
        for (int i = 0; i < STUDENTS; i++) {
            system.students().register(new Student("S" + i, "Student " + i, "s" + i + "@x.com"));
        }

        ExecutorService producers = Executors.newFixedThreadPool(16);
        for (int i = 0; i < STUDENTS; i++) {
            String studentId = "S" + i;
            // Q1 (2 marks) always right; Q2 (3 marks) right for even ids; Q3 (5 marks) wrong.
            Map<String, String> answers = Map.of(
                    "Q1", "alpha", "Q2", i % 2 == 0 ? "beta" : "nope", "Q3", "wrong");
            for (int attempt = 0; attempt < 2; attempt++) {
                producers.execute(() -> {
                    try {
                        system.submissions().submit(studentId, "E1", answers);
                    } catch (DuplicateSubmissionException e) {
                        duplicates.incrementAndGet();
                    }
                });
            }
        }
        producers.shutdown();
        assertTrue(producers.awaitTermination(30, TimeUnit.SECONDS));
        system.close();

        assertEquals(STUDENTS, duplicates.get());
        assertEquals(STUDENTS, system.results().resultsForExam("E1").size());
        assertEquals(0, system.failedEvaluations());
        for (int i = 0; i < STUDENTS; i++) {
            Result result = system.results().find("S" + i, "E1").orElseThrow();
            assertEquals(i % 2 == 0 ? 5 : 2, result.score(), "wrong score for S" + i);
        }
    }

    @Test
    void shouldRejectLateSubmissionsAndProduceNoResult() {
        ExamSystem system = new ExamSystem(TestFixtures.CLOCK, new ExactMatchEvaluator());
        Exam closed = TestFixtures.examWithDeadline("LATE", Duration.ZERO);
        system.exams().createExam(closed);
        system.students().register(new Student("S1", "Ayesha", "a@x.com"));

        try {
            org.junit.jupiter.api.Assertions.assertThrows(DeadlineExceededException.class,
                    () -> system.submissions().submit("S1", "LATE", Map.of("Q1", "alpha")));
        } finally {
            system.close();
        }

        assertTrue(system.results().resultsForExam("LATE").isEmpty());
    }
}
