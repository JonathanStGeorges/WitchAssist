package dev.witchassist.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ModuleRuntime {
    private final ModuleDescriptor descriptor;
    private final ModuleExecutionOwner owner;
    private final ExecutionContext context;
    private boolean enabled;

    ModuleRuntime(ModuleDescriptor descriptor, ModuleExecutionOwner owner) {
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
        this.owner = Objects.requireNonNull(owner, "owner");
        if (!descriptor.ownerId().equals(owner.ownerId())) {
            throw new IllegalArgumentException("ownerId mismatch for " + descriptor.name());
        }
        this.context = new ExecutionContext(descriptor, owner.ownerId());
    }

    public ModuleDescriptor descriptor() {
        return descriptor;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<WorkRecord> workRecords() {
        return context.workRecords();
    }

    public int activeResourceCount() {
        return context.activeResourceCount();
    }

    public int releasedResourceCount() {
        return context.releasedResourceCount();
    }

    public boolean hasWorkType(WorkRecordType type) {
        return context.workRecords().stream().anyMatch(record -> record.type() == type);
    }

    public void enable() {
        if (enabled) {
            return;
        }
        enabled = true;
        invoke("enable", true, () -> owner.onEnable(context));
    }

    public void tick() {
        if (!enabled) {
            return;
        }
        invoke("tick", true, () -> owner.onTick(context));
    }

    public void disable() {
        if (!enabled) {
            return;
        }
        try {
            owner.onDisable(context);
        } finally {
            context.releaseAll("disable-finalizer");
            enabled = false;
        }
    }

    public void fail(Throwable error) {
        if (!enabled) {
            return;
        }
        Throwable actual = Objects.requireNonNull(error, "error");
        try {
            owner.onError(context, actual);
        } finally {
            context.releaseAll("error-finalizer");
            enabled = false;
        }
    }

    public void panic(String reason) {
        if (!enabled) {
            return;
        }
        String actualReason = reason == null || reason.isBlank() ? "panic" : reason;
        try {
            owner.onPanic(context, actualReason);
        } finally {
            context.releaseAll("panic-finalizer");
            enabled = false;
        }
    }

    private void invoke(String phase, boolean requireWorkSignal, Runnable callback) {
        int workCountBefore = context.workRecords().size();
        try {
            callback.run();
        } catch (RuntimeException exception) {
            enabled = false;
            context.record(WorkRecordType.ERROR, "Unhandled " + phase + " exception for " + descriptor.slug() + ".");
            context.releaseAll("exception-finalizer");
            throw exception;
        }
        if (requireWorkSignal && context.workRecords().size() == workCountBefore) {
            enabled = false;
            context.releaseAll("missing-signal");
            throw new IllegalStateException("Owner " + owner.ownerId() + " produced no work during " + phase);
        }
    }

    public static final class ExecutionContext {
        private final ModuleDescriptor descriptor;
        private final String ownerId;
        private final List<WorkRecord> workRecords = new ArrayList<>();
        private final Map<String, ResourceHandle> resources = new LinkedHashMap<>();
        private long sequence;
        private int cycle;

        ExecutionContext(ModuleDescriptor descriptor, String ownerId) {
            this.descriptor = descriptor;
            this.ownerId = ownerId;
        }

        public ModuleDescriptor descriptor() {
            return descriptor;
        }

        public ResourceHandle claimResource(String name) {
            String normalizedName = ModuleIds.requireText(name, "resourceName");
            String key = ownerId + ":" + normalizedName;
            ResourceHandle existing = resources.get(key);
            if (existing != null && !existing.released()) {
                return existing;
            }
            ResourceHandle handle = new ResourceHandle(key);
            resources.put(key, handle);
            return handle;
        }

        public void record(WorkRecordType type, String detail) {
            workRecords.add(new WorkRecord(++sequence, descriptor.name(), ownerId, type, detail));
        }

        public int nextCycle() {
            cycle += 1;
            return cycle;
        }

        public void releaseAll(String reason) {
            int released = 0;
            for (ResourceHandle handle : resources.values()) {
                if (!handle.released()) {
                    handle.release();
                    released += 1;
                }
            }
            if (released > 0) {
                record(WorkRecordType.CLEANUP, "Released " + released + " owner resources during " + reason + ".");
            }
        }

        public List<WorkRecord> workRecords() {
            return List.copyOf(workRecords);
        }

        public int activeResourceCount() {
            return (int) resources.values().stream().filter(handle -> !handle.released()).count();
        }

        public int releasedResourceCount() {
            return (int) resources.values().stream().filter(ResourceHandle::released).count();
        }
    }

    public static final class ResourceHandle implements Serializable {
        private final String id;
        private boolean released;

        ResourceHandle(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public boolean released() {
            return released;
        }

        void release() {
            released = true;
        }
    }
}
