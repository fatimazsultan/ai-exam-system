package com.examsystem.result;

import com.examsystem.common.Validate;

/** Final, immutable exam result for one student. */
public record Result(String studentId, String examId, int score, int totalMarks,
                     double percentage, String grade) {

    public Result {
        Validate.requireText(studentId, "Student id");
        Validate.requireText(examId, "Exam id");
        if (score < 0 || score > totalMarks) {
            throw new IllegalArgumentException(
                    "Score " + score + " must be between 0 and " + totalMarks);
        }
    }

    public static Result of(String studentId, String examId, int score, int totalMarks) {
        double percentage = totalMarks == 0 ? 0 : score * 100.0 / totalMarks;
        return new Result(studentId, examId, score, totalMarks, percentage,
                GradeCalculator.gradeFor(percentage));
    }
}
