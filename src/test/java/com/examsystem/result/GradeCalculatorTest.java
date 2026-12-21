package com.examsystem.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Written test-first: see README for the Red-Green-Refactor history. */
class GradeCalculatorTest {

    @ParameterizedTest
    @CsvSource({
        "100, A", "90, A", "89.99, B", "80, B", "79.99, C",
        "70, C", "69.99, D", "60, D", "59.99, F", "0, F"
    })
    void shouldMapPercentageToGradeIncludingBoundaries(double percentage, String expected) {
        assertEquals(expected, GradeCalculator.gradeFor(percentage));
    }

    @Test
    void shouldRejectNegativePercentage() {
        assertThrows(IllegalArgumentException.class, () -> GradeCalculator.gradeFor(-0.1));
    }

    @Test
    void shouldRejectPercentageAboveHundred() {
        assertThrows(IllegalArgumentException.class, () -> GradeCalculator.gradeFor(100.1));
    }
}
