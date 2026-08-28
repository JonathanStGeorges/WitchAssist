package dev.witchassist.integration;

public record ModProbeResult(boolean present, String version, String failureMessage) {
    public static ModProbeResult absent() {
        return new ModProbeResult(false, null, null);
    }

    public static ModProbeResult present(String version) {
        return new ModProbeResult(true, version, null);
    }

    public static ModProbeResult failed(String failureMessage) {
        return new ModProbeResult(false, null, requireFailureMessage(failureMessage));
    }

    public ModProbeResult {
        if (version != null && version.isBlank()) {
            throw new IllegalArgumentException("Probe version must not be blank");
        }
        if (failureMessage != null && failureMessage.isBlank()) {
            throw new IllegalArgumentException("Probe failure message must not be blank");
        }
    }

    public boolean failed() {
        return failureMessage != null;
    }

    private static String requireFailureMessage(String failureMessage) {
        if (failureMessage == null || failureMessage.isBlank()) {
            throw new IllegalArgumentException("Probe failure message must not be blank");
        }
        return failureMessage;
    }
}
