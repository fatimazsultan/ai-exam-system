package com.examsystem.submission;

import com.examsystem.common.Validate;
import java.time.Instant;
import java.util.Map;

/** Immutable student submission: answers keyed by question id. */
public record Submission(String studentId, String examId,
                         Map<String, String> answers, Instant submittedAt) {

    public Submission {
        Validate.requireText(studentId, "Student id");
        Validate.requireText(examId, "Exam id");
        Validate.requireNonNull(answers, "Answers");
        Validate.requireNonNull(submittedAt, "Submission time");
        answers = Map.copyOf(answers);
    }
}
