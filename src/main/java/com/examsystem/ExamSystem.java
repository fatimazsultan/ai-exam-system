package com.examsystem;

import com.examsystem.exam.ExamService;
import com.examsystem.pipeline.SubmissionProcessor;
import com.examsystem.result.AnswerEvaluator;
import com.examsystem.result.EvaluationService;
import com.examsystem.result.ResultService;
import com.examsystem.student.StudentService;
import com.examsystem.submission.Submission;
import com.examsystem.submission.SubmissionService;
import java.time.Clock;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Facade that wires the four modules together and owns the thread pools. */
public class ExamSystem implements AutoCloseable {

    private static final int QUEUE_CAPACITY = 100;
    private static final int WORKER_THREADS = 4;
    private static final int EVALUATION_THREADS = 4;

    private final StudentService studentService = new StudentService();
    private final ExamService examService;
    private final SubmissionService submissionService;
    private final ResultService resultService = new ResultService();
    private final SubmissionProcessor processor;
    private final ExecutorService evaluationPool;
    private final AtomicBoolean closed = new AtomicBoolean();

    public ExamSystem(Clock clock, AnswerEvaluator evaluator) {
        BlockingQueue<Submission> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
        this.examService = new ExamService(clock);
        this.submissionService = new SubmissionService(studentService, examService, queue, clock);
        this.evaluationPool = Executors.newFixedThreadPool(EVALUATION_THREADS);
        EvaluationService evaluationService = new EvaluationService(evaluator, evaluationPool);
        this.processor = new SubmissionProcessor(
                queue, examService, evaluationService, resultService, WORKER_THREADS);
        this.processor.start();
    }

    public StudentService students() {
        return studentService;
    }

    public ExamService exams() {
        return examService;
    }

    public SubmissionService submissions() {
        return submissionService;
    }

    public ResultService results() {
        return resultService;
    }

    public int failedEvaluations() {
        return processor.failedCount();
    }

    /** Drains the queue, waits for all evaluations, then releases the thread pools. */
    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            processor.shutdownAndAwait();
            evaluationPool.shutdown();
            evaluationPool.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            evaluationPool.shutdownNow();
        }
    }
}
