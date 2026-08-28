package dev.witchassist.core;

public interface ModuleExecutionOwner {
    String ownerId();

    void onEnable(ModuleRuntime.ExecutionContext context);

    void onTick(ModuleRuntime.ExecutionContext context);

    void onDisable(ModuleRuntime.ExecutionContext context);

    void onError(ModuleRuntime.ExecutionContext context, Throwable error);

    void onPanic(ModuleRuntime.ExecutionContext context, String reason);
}
