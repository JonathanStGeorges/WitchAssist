package dev.witchassist.integration;

@FunctionalInterface
public interface ModPresenceProbe {
    ModProbeResult probe(String modId);
}
