package com.examsystem.pipeline;

import com.examsystem.exam.Exam;
import com.examsystem.exam.ExamService;
import com.examsystem.result.EvaluationService;
import com.examsystem.result.ResultService;
import com.examsystem.submission.Submission;
import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumer side of the producer-consumer pipeline.
 *
 * <p>A fixed pool of worker threads takes submissions from the {@link BlockingQueue} and
 * starts asynchronous evaluation for each. Results are saved when evaluation completes.
 */
public class SubmissionProcessor {

    private static final Logger LOGGER = Logger.getLogger(SubmissionProcessor.class.getName());
    private static final long AWAIT_MINUTES = 1;

    /** Sentinel that tells a worker to stop after all earlier submissions are taken. */
    private static final Submission POISON_PILL =
            new Submission("POISON", "POISON", Map.of(), Instant.EPOCH);

    private final BlockingQueue<Submission> queue;
    private final ExamService examService;
    private final EvaluationService evaluationService;
    private final ResultService resultService;
    private final int workerCount;
    private final ExecutorService workers;

    private final Queue<CompletableFuture<Void>> inFlight = new ConcurrentLinkedQueue<>();
    private final AtomicInteger failedCount = new AtomicInteger();

    public SubmissionProcessor(BlockingQueue<Submission> queue, ExamService examService,
                               EvaluationService evaluationService,
                               ResultService resultService, int workerCount) {
        this.queue = queue;
        this.examService = examService;
        this.evaluationService = evaluationService;
        this.resultService = resultService;
        this.workerCount = workerCount;
        this.workers = Executors.newFixedThreadPool(workerCount);
    }

    public void start() {
        for (int i = 0; i < workerCount; i++) {
            workers.execute(this::consumeLoop);
        }
    }

    /** Stops accepting work, finishes everything already queued, then returns. */
    public void shutdownAndAwait() throws InterruptedException {
        for (int i = 0; i < workerCount; i++) {
            queue.put(POISON_PILL);
        }
        workers.shutdown();
        if (!workers.awaitTermination(AWAIT_MINUTES, TimeUnit.MINUTES)) {
            workers.shutdownNow();
        }
        CompletableFuture.allOf(inFlight.toArray(new CompletableFuture<?>[0])).join();
    }

    public int failedCount() {
        return failedCount.get();
    }

    private void consumeLoop() {
        try {
            while (true) {
                Submission submission = queue.take();
                if (submission == POISON_PILL) {
                    return;
                }
                process(submission);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warning("Worker interrupted; stopping");
        }
    }

    private void process(Submission submission) {
        Exam exam = examService.find(submission.examId()).orElse(null);
        if (exam == null) {
            failedCount.incrementAndGet();
            LOGGER.warning("Exam not found for submission of " + submission.studentId());
            return;
        }
        CompletableFuture<Void> pipeline = evaluationService.evaluateAsync(submission, exam)
                .thenAccept(resultService::save)
                .exceptionally(error -> {
                    failedCount.incrementAndGet();
                    LOGGER.log(Level.SEVERE,
                            "Evaluation failed for " + submission.studentId(), error);
                    return null;
                });
        inFlight.add(pipeline);
    }
}
