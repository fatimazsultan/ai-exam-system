package com.examsystem.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.examsystem.TestFixtures;
import com.examsystem.exam.Exam;
import com.examsystem.exam.Question;
import com.examsystem.submission.Submission;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Test;

class EvaluationServiceTest {

    private static final Executor DIRECT = Runnable::run;

    private final Exam exam = TestFixtures.openExam("E1");
    private final EvaluationService service =
            new EvaluationService(new ExactMatchEvaluator(), DIRECT);

    private Submission submissionWith(Map<String, String> answers) {
        return new Submission("S1", "E1", answers, TestFixtures.NOW);
    }

    @Test
    void shouldAwardFullMarksForAllCorrectAnswers() throws Exception {
        Result result = service.evaluateAsync(submissionWith(
                Map.of("Q1", "alpha", "Q2", "beta", "Q3", "gamma")), exam).get();

        assertEquals(10, result.score());
        assertEquals(100.0, result.percentage());
        assertEquals("A", result.grade());
    }

    @Test
    void shouldAwardPartialMarksAndIgnoreCaseAndWhitespace() throws Exception {
        Result result = service.evaluateAsync(submissionWith(
                Map.of("Q1", "  ALPHA ", "Q2", "wrong", "Q3", "gamma")), exam).get();

        assertEquals(7, result.score());
        assertEquals(70.0, result.percentage());
        assertEquals("C", result.grade());
    }

    @Test
    void shouldGiveZeroForMissingAnswers() throws Exception {
        Result result = service.evaluateAsync(submissionWith(Map.of()), exam).get();

        assertEquals(0, result.score());
        assertEquals("F", result.grade());
    }

    @Test
    void shouldEvaluateEveryQuestionExactlyOnceUsingMockedEvaluator() throws Exception {
        AnswerEvaluator evaluator = mock(AnswerEvaluator.class);
        when(evaluator.evaluate(any(Question.class), anyString())).thenReturn(1);
        EvaluationService mocked = new EvaluationService(evaluator, DIRECT);

        Result result = mocked.evaluateAsync(submissionWith(
                Map.of("Q1", "a", "Q2", "b", "Q3", "c")), exam).get();

        assertEquals(3, result.score());
        verify(evaluator, times(3)).evaluate(any(Question.class), anyString());
    }

    @Test
    void shouldPropagateEvaluatorFailure() {
        EvaluationService failing = new EvaluationService((question, answer) -> {
            throw new IllegalStateException("AI model unavailable");
        }, DIRECT);

        var future = failing.evaluateAsync(submissionWith(Map.of("Q1", "alpha")), exam);

        org.junit.jupiter.api.Assertions.assertThrows(ExecutionException.class, future::get);
    }
}
