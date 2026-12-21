package com.examsystem.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examsystem.TestFixtures;
import com.examsystem.exam.ExamService;
import com.examsystem.student.Student;
import com.examsystem.student.StudentService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissionServiceTest {

    private static final Map<String, String> ANSWERS = Map.of("Q1", "alpha");

    private BlockingQueue<Submission> queue;
    private SubmissionService service;

    @BeforeEach
    void setUp() {
        StudentService students = new StudentService();
        students.register(new Student("S1", "Ayesha", "a@giki.edu.pk"));
        ExamService exams = new ExamService(TestFixtures.CLOCK);
        exams.createExam(TestFixtures.openExam("OPEN"));
        exams.createExam(TestFixtures.openExam("OPEN-2"));
        exams.createExam(TestFixtures.examWithDeadline("CLOSED", Duration.ZERO));
        queue = new LinkedBlockingQueue<>();
        service = new SubmissionService(students, exams, queue, TestFixtures.CLOCK);
    }

    @Test
    void shouldAcceptValidSubmissionAndQueueIt() {
        Submission submission = service.submit("S1", "OPEN", ANSWERS);

        assertEquals("S1", submission.studentId());
        assertEquals(1, queue.size());
    }

    @Test
    void shouldRejectDuplicateSubmission() {
        service.submit("S1", "OPEN", ANSWERS);

        assertThrows(DuplicateSubmissionException.class,
                () -> service.submit("S1", "OPEN", ANSWERS));
        assertEquals(1, queue.size());
    }

    @Test
    void shouldAllowSameStudentToSubmitDifferentExams() {
        service.submit("S1", "OPEN", ANSWERS);
        service.submit("S1", "OPEN-2", ANSWERS);

        assertEquals(2, queue.size());
    }

    @Test
    void shouldRejectSubmissionAtDeadline() {
        assertThrows(DeadlineExceededException.class,
                () -> service.submit("S1", "CLOSED", ANSWERS));
        assertTrue(queue.isEmpty());
    }

    @Test
    void shouldRejectUnknownStudent() {
        assertThrows(InvalidSubmissionException.class,
                () -> service.submit("nobody", "OPEN", ANSWERS));
    }

    @Test
    void shouldRejectUnknownExam() {
        assertThrows(InvalidSubmissionException.class,
                () -> service.submit("S1", "missing", ANSWERS));
    }

    @Test
    void shouldLetExactlyOneOfManySimultaneousDuplicatesSucceed() throws Exception {
        int attempts = 50;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger duplicates = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    service.submit("S1", "OPEN", ANSWERS);
                    accepted.incrementAndGet();
                } catch (DuplicateSubmissionException e) {
                    duplicates.incrementAndGet();
                }
                return null;
            }));
        }
        startGate.countDown();
        for (Future<?> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(1, accepted.get());
        assertEquals(attempts - 1, duplicates.get());
        assertEquals(1, queue.size());
    }
}
