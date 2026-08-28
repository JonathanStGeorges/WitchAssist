package dev.witchassist.automation;

public final class CancellationToken {
    private boolean cancelled;

    private CancellationToken(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public static CancellationToken active() {
        return new CancellationToken(false);
    }

    public static CancellationToken cancelled() {
        return new CancellationToken(true);
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }
}
