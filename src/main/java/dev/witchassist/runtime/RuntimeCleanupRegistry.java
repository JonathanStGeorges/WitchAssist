package dev.witchassist.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class RuntimeCleanupRegistry {
    private final Map<String, RegisteredCleanup> handles = new LinkedHashMap<>();
    private int releasedCount;

    CleanupLease register(WitchAssistRuntime.CleanupKind kind, String name, Runnable action) {
        Objects.requireNonNull(kind, "kind");
        String actualName = requireText(name, "name");
        Runnable actualAction = Objects.requireNonNull(action, "action");
        String key = kind.name() + ":" + actualName;
        RegisteredCleanup cleanup = new RegisteredCleanup(kind, key, actualAction);
        RegisteredCleanup previous = handles.put(key, cleanup);
        if (previous != null) {
            previous.release();
            releasedCount += 1;
        }
        return new CleanupLease(key);
    }

    int activeCount() {
        return handles.size();
    }

    int releasedCount() {
        return releasedCount;
    }

    void releaseAll(String reason) {
        if (handles.isEmpty()) {
            return;
        }
        Map<String, RegisteredCleanup> snapshot = new LinkedHashMap<>(handles);
        handles.clear();
        for (RegisteredCleanup cleanup : snapshot.values()) {
            cleanup.release();
            releasedCount += 1;
        }
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }

    final class CleanupLease implements AutoCloseable {
        private final String key;

        private CleanupLease(String key) {
            this.key = key;
        }

        @Override
        public void close() {
            RegisteredCleanup cleanup = handles.remove(key);
            if (cleanup == null) {
                return;
            }
            cleanup.release();
            releasedCount += 1;
        }
    }

    private record RegisteredCleanup(
            WitchAssistRuntime.CleanupKind kind,
            String key,
            Runnable action) {

        private void release() {
            action.run();
        }
    }
}
