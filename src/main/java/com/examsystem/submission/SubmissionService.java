package com.examsystem.submission;

import com.examsystem.exam.Exam;
import com.examsystem.exam.ExamService;
import com.examsystem.student.StudentService;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Producer side of the producer-consumer pipeline.
 *
 * <p>Many student threads call {@link #submit}. Each valid submission is placed on a
 * bounded {@link BlockingQueue}; worker threads consume it later. A {@link ReentrantLock}
 * guards the "already submitted" set so exactly one of several simultaneous duplicate
 * attempts can succeed.
 */
public class SubmissionService {

    private final StudentService studentService;
    private final ExamService examService;
    private final BlockingQueue<Submission> queue;
    private final Clock clock;

    private final Set<String> acceptedKeys = new HashSet<>();
    private final ReentrantLock lock = new ReentrantLock();

    public SubmissionService(StudentService studentService, ExamService examService,
                             BlockingQueue<Submission> queue, Clock clock) {
        this.studentService = studentService;
        this.examService = examService;
        this.queue = queue;
        this.clock = clock;
    }

    public Submission submit(String studentId, String examId, Map<String, String> answers) {
        Exam exam = validateParticipants(studentId, examId);
        Instant now = clock.instant();
        if (!examService.isOpen(exam)) {
            throw new DeadlineExceededException(examId);
        }

        String key = keyOf(studentId, examId);
        claim(key, studentId, examId);

        Submission submission = new Submission(studentId, examId, answers, now);
        try {
            queue.put(submission);
        } catch (InterruptedException e) {
            release(key);
            Thread.currentThread().interrupt();
            throw new SubmissionException("Interrupted while queueing submission", e);
        }
        return submission;
    }

    private Exam validateParticipants(String studentId, String examId) {
        if (!studentService.exists(studentId)) {
            throw new InvalidSubmissionException("Unknown student: " + studentId);
        }
        return examService.find(examId)
                .orElseThrow(() -> new InvalidSubmissionException("Unknown exam: " + examId));
    }

    private void claim(String key, String studentId, String examId) {
        lock.lock();
        try {
            if (!acceptedKeys.add(key)) {
                throw new DuplicateSubmissionException(studentId, examId);
            }
        } finally {
            lock.unlock();
        }
    }

    private void release(String key) {
        lock.lock();
        try {
            acceptedKeys.remove(key);
        } finally {
            lock.unlock();
        }
    }

    private static String keyOf(String studentId, String examId) {
        return studentId + "::" + examId;
    }
}
