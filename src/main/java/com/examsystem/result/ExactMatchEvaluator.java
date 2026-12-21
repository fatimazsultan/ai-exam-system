package com.examsystem.result;

import com.examsystem.exam.Question;

/** Default evaluator: full marks for a case-insensitive, trimmed exact match. */
public class ExactMatchEvaluator implements AnswerEvaluator {

    @Override
    public int evaluate(Question question, String answer) {
        if (answer == null || answer.isBlank()) {
            return 0;
        }
        boolean correct = question.correctAnswer().trim().equalsIgnoreCase(answer.trim());
        return correct ? question.marks() : 0;
    }
}
