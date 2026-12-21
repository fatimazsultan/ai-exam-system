package com.examsystem.result;

/** Converts a percentage into a letter grade (feature developed with TDD). */
public final class GradeCalculator {

    private static final double MAX_PERCENTAGE = 100;
    private static final double GRADE_A_MIN = 90;
    private static final double GRADE_B_MIN = 80;
    private static final double GRADE_C_MIN = 70;
    private static final double GRADE_D_MIN = 60;

    private GradeCalculator() {
    }

    public static String gradeFor(double percentage) {
        validate(percentage);
        if (percentage >= GRADE_A_MIN) {
            return "A";
        }
        if (percentage >= GRADE_B_MIN) {
            return "B";
        }
        if (percentage >= GRADE_C_MIN) {
            return "C";
        }
        if (percentage >= GRADE_D_MIN) {
            return "D";
        }
        return "F";
    }

    private static void validate(double percentage) {
        if (percentage < 0 || percentage > MAX_PERCENTAGE) {
            throw new IllegalArgumentException(
                    "Percentage must be between 0 and 100: " + percentage);
        }
    }
}
