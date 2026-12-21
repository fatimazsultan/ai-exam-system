package com.examsystem.submission;

/** Thrown when a submission arrives at or after the exam deadline. */
public class DeadlineExceededException extends SubmissionException {

    private static final long serialVersionUID = 1L;

    public DeadlineExceededException(String examId) {
        super("Deadline has passed for exam " + examId);
    }
}
