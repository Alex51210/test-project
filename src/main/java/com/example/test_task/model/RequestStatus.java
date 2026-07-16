package com.example.test_task.model;

import java.util.Set;

public enum RequestStatus {

    NEW,
    IN_PROGRESS,
    COMPLETED;

    private static final java.util.Map<RequestStatus, Set<RequestStatus>> ALLOWED_TRANSITIONS = java.util.Map.of(
            NEW,          Set.of(IN_PROGRESS),
            IN_PROGRESS,  Set.of(COMPLETED),
            COMPLETED,    Set.of()
    );

    public boolean canTransitionTo(RequestStatus target) {
        return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }
}
