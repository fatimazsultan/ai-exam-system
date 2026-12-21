package com.examsystem.result;

import com.examsystem.exam.Exam;
import com.examsystem.exam.Question;
import com.examsystem.submission.Submission;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Evaluates every answer of a submission asynchronously and combines the scores. */
public class EvaluationService {

    private final AnswerEvaluator evaluator;
    private final Executor executor;

    public EvaluationService(AnswerEvaluator evaluator, Executor executor) {
        this.evaluator = evaluator;
        this.executor = executor;
    }

    public CompletableFuture<Result> evaluateAsync(Submission submission, Exam exam) {
        List<CompletableFuture<Integer>> answerScores = exam.questions().stream()
                .map(question -> scoreAsync(question, submission))
                .toList();

        return CompletableFuture
                .allOf(answerScores.toArray(new CompletableFuture<?>[0]))
                .thenApply(done -> sum(answerScores))
                .thenApply(score -> Result.of(
                        submission.studentId(), exam.id(), score, exam.totalMarks()));
    }

    private CompletableFuture<Integer> scoreAsync(Question question, Submission submission) {
        String answer = submission.answers().get(question.id());
        return CompletableFuture.supplyAsync(
                () -> evaluator.evaluate(question, answer), executor);
    }

    private static int sum(List<CompletableFuture<Integer>> scores) {
        return scores.stream().mapToInt(CompletableFuture::join).sum();
    }
}
