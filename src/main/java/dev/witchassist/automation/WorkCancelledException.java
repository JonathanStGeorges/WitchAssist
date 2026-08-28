package dev.witchassist.automation;

public final class WorkCancelledException extends RuntimeException {
    public WorkCancelledException() {
        super("Automation work was cancelled");
    }
}
