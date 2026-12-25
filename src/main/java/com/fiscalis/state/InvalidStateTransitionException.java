package com.fiscalis.state;

/** Thrown when an action is not allowed in the return's current state. */
public class InvalidStateTransitionException extends RuntimeException {

    private final String currentStateName;
    private final String attemptedAction;

    public InvalidStateTransitionException(String currentStateName, String attemptedAction) {
        super("Cannot " + attemptedAction + ": return is " + currentStateName);
        this.currentStateName = currentStateName;
        this.attemptedAction = attemptedAction;
    }

    public String getCurrentStateName() { return currentStateName; }
    public String getAttemptedAction() { return attemptedAction; }
}
