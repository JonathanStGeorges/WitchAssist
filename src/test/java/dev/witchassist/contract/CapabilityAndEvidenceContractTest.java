package dev.witchassist.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.witchassist.core.ModuleMatrixWriter;
import dev.witchassist.integration.CapabilityRegistry;
import dev.witchassist.integration.CapabilitySnapshot;
import dev.witchassist.integration.CapabilityState;
import dev.witchassist.integration.CapabilityStatus;
import dev.witchassist.integration.ModProbeResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CapabilityAndEvidenceContractTest {
    @Test
    void defaultCapabilitiesResolveAsAbsentWhenNoCandidateModsAreInstalled() {
        CapabilitySnapshot snapshot = new CapabilityRegistry(modId -> ModProbeResult.absent()).snapshot();

        assertEquals(CapabilityRegistry.defaultDefinitions().size(), snapshot.statuses().size());
        assertEquals(snapshot.statuses().size(), snapshot.count(CapabilityState.ABSENT));
        assertTrue(snapshot.statuses().stream().allMatch(status -> status.activeModId() == null));
    }

    @Test
    void defaultCapabilitySnapshotSortsStatusesByDisplayName() {
        CapabilitySnapshot snapshot = new CapabilityRegistry(modId -> ModProbeResult.absent()).snapshot();

        List<String> sortedNames = snapshot.sortedStatuses().stream()
                .map(status -> status.definition().displayName())
                .toList();

        assertIterableEquals(List.of(
                "Backpacks",
                "Baritone",
                "Litematica",
                "MaLiLib",
                "Mod Menu",
                "Origins / Player Size",
                "Recipe Compatibility / Polymorph",
                "Scriptor / Linguist",
                "Sodium"
        ), sortedNames);
    }

    @Test
    void failedProbeExceptionsBecomeFailureStatuses() {
        CapabilityStatus status = new CapabilityRegistry(modId -> {
            throw new IllegalStateException("native bridge offline");
        }).snapshot().statuses().getFirst();

        assertEquals(CapabilityState.FAILED, status.state());
        assertFalse(status.probeDetails().isEmpty());
        assertTrue(status.probeDetails().getFirst().contains("probe failed"));
    }

    @Test
    void moduleMatrixEvidenceFilesPointToExistingCheckedInTests() {
        List<Path> evidencePaths = Arrays.stream(ModuleMatrixWriter.EVIDENCE_FILES.split("; "))
                .map(Path::of)
                .toList();

        assertEquals(3, evidencePaths.size());
        assertTrue(evidencePaths.stream().allMatch(Files::exists));
    }

    @Test
    void passOneGuiReportPreservesAutomatedVsLiveEvidenceBoundary() throws Exception {
        String report = Files.readString(Path.of("docs/testing/PASS-1-UI.md"));

        assertTrue(report.contains("headless geometry cannot substitute"));
        assertTrue(report.contains("Final result: BLOCKED"));
    }
}
