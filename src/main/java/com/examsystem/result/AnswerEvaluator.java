package com.examsystem.result;

import com.examsystem.exam.Question;

/**
 * Strategy for scoring one answer. Replace the default implementation with a call to an
 * AI model without touching the rest of the system.
 */
@FunctionalInterface
public interface AnswerEvaluator {

    /** Returns the marks awarded (0..question.marks()) for the given answer. */
    int evaluate(Question question, String answer);
}
