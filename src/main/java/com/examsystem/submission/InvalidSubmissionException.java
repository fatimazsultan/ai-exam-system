package com.examsystem.submission;

/** Thrown for an unknown student or an unknown exam. */
public class InvalidSubmissionException extends SubmissionException {

    private static final long serialVersionUID = 1L;

    public InvalidSubmissionException(String message) {
        super(message);
    }
}
