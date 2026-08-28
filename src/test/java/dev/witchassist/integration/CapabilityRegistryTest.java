package dev.witchassist.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class CapabilityRegistryTest {
    @Test
    void resolvesAvailableAbsentIncompatibleAndFailedCapabilities() {
        CapabilityDefinition availableDefinition = new CapabilityDefinition(
                "available",
                "Available Capability",
                List.of(new CapabilityDefinition.ModCandidate("present-mod", "Present Mod", VersionRule.atLeast("1.2.0"))));
        CapabilityDefinition absentDefinition = new CapabilityDefinition(
                "absent",
                "Absent Capability",
                List.of(new CapabilityDefinition.ModCandidate("missing-mod", "Missing Mod", VersionRule.any())));
        CapabilityDefinition incompatibleDefinition = new CapabilityDefinition(
                "incompatible",
                "Incompatible Capability",
                List.of(new CapabilityDefinition.ModCandidate("old-mod", "Old Mod", VersionRule.atLeast("2.0.0"))));
        CapabilityDefinition failedDefinition = new CapabilityDefinition(
                "failed",
                "Failed Capability",
                List.of(new CapabilityDefinition.ModCandidate("broken-mod", "Broken Mod", VersionRule.any())));

        Map<String, ModProbeResult> results = Map.of(
                "present-mod", ModProbeResult.present("1.2.3"),
                "missing-mod", ModProbeResult.absent(),
                "old-mod", ModProbeResult.present("1.0.0"),
                "broken-mod", ModProbeResult.failed("probe offline"));

        CapabilityRegistry registry = new CapabilityRegistry(results::get, List.of(availableDefinition, absentDefinition, incompatibleDefinition, failedDefinition));
        CapabilitySnapshot snapshot = registry.snapshot();

        assertEquals(1, snapshot.count(CapabilityState.AVAILABLE));
        assertEquals(1, snapshot.count(CapabilityState.ABSENT));
        assertEquals(1, snapshot.count(CapabilityState.INCOMPATIBLE));
        assertEquals(1, snapshot.count(CapabilityState.FAILED));

        assertEquals("present-mod", snapshot.statuses().get(0).activeModId());
        assertTrue(snapshot.statuses().get(2).message().contains("expected >= 2.0.0"));
        assertTrue(snapshot.statuses().get(3).message().contains("Probe failed"));
    }

    @Test
    void prefersCompatibleFallbackCandidateBeforeReportingFailure() {
        CapabilityDefinition definition = new CapabilityDefinition(
                "fallback",
                "Fallback Capability",
                List.of(
                        new CapabilityDefinition.ModCandidate("broken-mod", "Broken Mod", VersionRule.any()),
                        new CapabilityDefinition.ModCandidate("working-mod", "Working Mod", VersionRule.atLeast("5.0.0"))));

        CapabilityRegistry registry = new CapabilityRegistry(
                modId -> switch (modId) {
                    case "broken-mod" -> ModProbeResult.failed("native bridge unavailable");
                    case "working-mod" -> ModProbeResult.present("5.1.0");
                    default -> ModProbeResult.absent();
                },
                List.of(definition));

        CapabilityStatus status = registry.snapshot().statuses().getFirst();

        assertEquals(CapabilityState.AVAILABLE, status.state());
        assertEquals("working-mod", status.activeModId());
        assertTrue(status.probeDetails().stream().anyMatch(detail -> detail.contains("broken-mod: probe failed")));
    }
}
