package com.examsystem.submission;

/** Thrown when a student submits the same exam more than once. */
public class DuplicateSubmissionException extends SubmissionException {

    private static final long serialVersionUID = 1L;

    public DuplicateSubmissionException(String studentId, String examId) {
        super("Duplicate submission: student " + studentId + " already submitted exam " + examId);
    }
}
