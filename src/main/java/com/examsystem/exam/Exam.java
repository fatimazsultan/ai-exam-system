package com.examsystem.exam;

import com.examsystem.common.Validate;
import java.time.Instant;
import java.util.List;

/** Immutable exam definition: questions plus a submission deadline. */
public record Exam(String id, String title, List<Question> questions, Instant deadline) {

    public Exam {
        Validate.requireText(id, "Exam id");
        Validate.requireText(title, "Exam title");
        Validate.requireNonNull(deadline, "Deadline");
        Validate.requireNonNull(questions, "Questions");
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("An exam needs at least one question");
        }
        questions = List.copyOf(questions);
    }

    public int totalMarks() {
        return questions.stream().mapToInt(Question::marks).sum();
    }
}
