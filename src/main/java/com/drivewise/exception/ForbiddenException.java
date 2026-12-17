package com.drivewise.exception;

/** The user is signed in but may not touch this record (e.g. another instructor's session). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
