package com.examsystem.submission;

/** Base type for every reason a submission can be rejected. */
public class SubmissionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SubmissionException(String message) {
        super(message);
    }

    public SubmissionException(String message, Throwable cause) {
        super(message, cause);
    }
}
