package com.examsystem.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResultServiceTest {

    private ResultService service;

    @BeforeEach
    void setUp() {
        service = new ResultService();
        service.save(Result.of("S2", "E1", 6, 10));
        service.save(Result.of("S1", "E1", 9, 10));
        service.save(Result.of("S3", "E1", 6, 10));
        service.save(Result.of("S9", "OTHER", 10, 10));
    }

    @Test
    void shouldFindSavedResult() {
        assertEquals(9, service.find("S1", "E1").orElseThrow().score());
        assertTrue(service.find("S1", "missing").isEmpty());
    }

    @Test
    void shouldRankHighestScoreFirstAndBreakTiesById() {
        List<Result> ranked = service.resultsForExam("E1");

        assertEquals(List.of("S1", "S2", "S3"),
                ranked.stream().map(Result::studentId).toList());
    }

    @Test
    void shouldCalculatePercentageAndGrade() {
        Result result = Result.of("S1", "E1", 45, 50);

        assertEquals(90.0, result.percentage());
        assertEquals("A", result.grade());
    }

    @Test
    void shouldRejectScoreAboveTotal() {
        assertThrows(IllegalArgumentException.class, () -> Result.of("S1", "E1", 11, 10));
    }

    @Test
    void shouldGenerateReportWithAverage() {
        String report = service.generateReport("E1");

        assertTrue(report.contains("Results for exam E1"));
        assertTrue(report.contains("Students: 3"));
        assertTrue(report.contains("Average: 70.00%"));
    }
}
