package com.examsystem.exam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examsystem.TestFixtures;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExamServiceTest {

    private ExamService service;

    @BeforeEach
    void setUp() {
        service = new ExamService(TestFixtures.CLOCK);
    }

    @Test
    void shouldBeOpenBeforeDeadline() {
        Exam exam = TestFixtures.examWithDeadline("E1", Duration.ofSeconds(1));

        assertTrue(service.isOpen(exam));
    }

    @Test
    void shouldBeClosedExactlyAtDeadline() {
        Exam exam = TestFixtures.examWithDeadline("E1", Duration.ZERO);

        assertFalse(service.isOpen(exam));
    }

    @Test
    void shouldBeClosedAfterDeadline() {
        Exam exam = TestFixtures.examWithDeadline("E1", Duration.ofSeconds(-1));

        assertFalse(service.isOpen(exam));
    }

    @Test
    void shouldCalculateTotalMarks() {
        assertEquals(10, TestFixtures.openExam("E1").totalMarks());
    }

    @Test
    void shouldRejectDuplicateExamId() {
        service.createExam(TestFixtures.openExam("E1"));

        assertThrows(IllegalArgumentException.class,
                () -> service.createExam(TestFixtures.openExam("E1")));
    }

    @Test
    void shouldRejectExamWithoutQuestions() {
        assertThrows(IllegalArgumentException.class,
                () -> new Exam("E1", "Empty", List.of(), TestFixtures.NOW));
    }
}
