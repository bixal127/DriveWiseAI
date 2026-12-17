package com.drivewise.exception;

/** A rule was broken (e.g. a time clash). The message is shown to the user. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
