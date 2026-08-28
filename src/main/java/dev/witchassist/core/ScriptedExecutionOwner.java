package dev.witchassist.core;

final class ScriptedExecutionOwner implements ModuleExecutionOwner {
    private final ModuleDescriptor descriptor;

    ScriptedExecutionOwner(ModuleDescriptor descriptor) {
        this.descriptor = descriptor;
    }

    @Override
    public String ownerId() {
        return descriptor.ownerId();
    }

    @Override
    public void onEnable(ModuleRuntime.ExecutionContext context) {
        context.claimResource("lease");
        context.claimResource("signal-bus");
        context.record(
                WorkRecordType.ENABLE,
                "Opened " + descriptor.name() + " owner lease for " + descriptor.category().displayName() + " coordination.");
        context.record(
                WorkRecordType.ACTIVE,
                "Published initial " + descriptor.slug() + " heartbeat for active module supervision.");
    }

    @Override
    public void onTick(ModuleRuntime.ExecutionContext context) {
        int cycle = context.nextCycle();
        context.record(
                WorkRecordType.ACTIVE,
                "Processed " + descriptor.slug() + " owner cycle " + cycle + " with active resource lease checks.");
    }

    @Override
    public void onDisable(ModuleRuntime.ExecutionContext context) {
        context.record(
                WorkRecordType.DISABLE,
                "Stopped " + descriptor.slug() + " execution and released runtime coordination handles.");
        context.releaseAll("disable");
    }

    @Override
    public void onError(ModuleRuntime.ExecutionContext context, Throwable error) {
        context.record(
                WorkRecordType.ERROR,
                "Error cleanup for " + descriptor.slug() + ": " + error.getClass().getSimpleName());
        context.releaseAll("error");
    }

    @Override
    public void onPanic(ModuleRuntime.ExecutionContext context, String reason) {
        context.record(
                WorkRecordType.PANIC,
                "Panic cleanup for " + descriptor.slug() + ": " + reason);
        context.releaseAll("panic");
    }
}
