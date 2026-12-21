package com.examsystem.exam;

import com.examsystem.common.Validate;

/** A single exam question with its reference answer and marks. */
public record Question(String id, String text, String correctAnswer, int marks) {

    public Question {
        Validate.requireText(id, "Question id");
        Validate.requireText(text, "Question text");
        Validate.requireText(correctAnswer, "Correct answer");
        Validate.requirePositive(marks, "Marks");
    }
}
