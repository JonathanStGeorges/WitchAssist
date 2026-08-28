package dev.witchassist.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class ModulePlatform {
    private final Map<String, ModuleRuntime> runtimes;

    public ModulePlatform(ModuleRegistry registry) {
        Objects.requireNonNull(registry, "registry");
        this.runtimes = new LinkedHashMap<>();
        for (ModuleRegistry.ModuleRegistration registration : registry.registrations()) {
            ModuleRuntime runtime = new ModuleRuntime(registration.descriptor(), registration.newOwner());
            runtimes.put(registration.descriptor().slug(), runtime);
        }
    }

    public ModuleRuntime runtime(String slug) {
        ModuleRuntime runtime = runtimes.get(slug);
        if (runtime == null) {
            throw new IllegalArgumentException("Unknown module slug: " + slug);
        }
        return runtime;
    }

    public Collection<ModuleRuntime> runtimes() {
        return runtimes.values();
    }

    public void panicAll(String reason) {
        for (ModuleRuntime runtime : runtimes.values()) {
            runtime.panic(reason);
        }
    }
}
