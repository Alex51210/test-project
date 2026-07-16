package com.example.test_task.exception;

import com.example.test_task.model.RequestStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(RequestStatus from, RequestStatus to) {
        super("Transition from " + from + " to " + to + " is not allowed");
    }
}
