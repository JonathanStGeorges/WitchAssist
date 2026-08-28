package dev.witchassist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertLinesMatch;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModuleMatrixWriterTest {
    @Test
    void generatedRowsMatchRegistryAndRequiredStatuses() {
        ModuleRegistry registry = ModuleRegistry.instance();
        List<ModuleMatrixWriter.ModuleMatrixRow> rows = ModuleMatrixWriter.rows(registry);

        assertEquals(ModuleRegistry.EXPECTED_MODULE_COUNT, rows.size());

        Set<String> modules = new HashSet<>();
        for (int index = 0; index < rows.size(); index += 1) {
            ModuleDescriptor descriptor = registry.registrations().get(index).descriptor();
            ModuleMatrixWriter.ModuleMatrixRow row = rows.get(index);

            assertTrue(modules.add(row.module()), "duplicate matrix module " + row.module());
            assertEquals(descriptor.name(), row.module());
            assertEquals(descriptor.category().displayName(), row.category());
            assertEquals(descriptor.ownerId(), row.executionOwner());
            assertEquals(ModuleMatrixWriter.DEFAULT_STATE, row.defaultState());
            assertEquals(ModuleMatrixWriter.BLOCKED, row.settingsTested());
            assertEquals(ModuleMatrixWriter.CONTRACT_PASS, row.enableResult());
            assertEquals(ModuleMatrixWriter.BLOCKED, row.activeBehaviourResult());
            assertEquals(ModuleMatrixWriter.CONTRACT_PASS, row.disableResult());
            assertEquals(ModuleMatrixWriter.CONTRACT_PASS, row.cleanupResult());
            assertEquals(ModuleMatrixWriter.CONTRACT_PASS, row.errorPathResult());
            assertEquals(ModuleMatrixWriter.BLOCKED, row.fullModpackResult());
            assertEquals(ModuleMatrixWriter.EVIDENCE_FILES, row.evidenceFiles());
            assertEquals(ModuleMatrixWriter.BLOCKED, row.finalResult());
        }
    }

    @Test
    void generatedCsvAndMarkdownUseRequiredColumnsAndRowCounts() {
        ModuleRegistry registry = ModuleRegistry.instance();
        String csv = ModuleMatrixWriter.toCsv(registry);
        String markdown = ModuleMatrixWriter.toMarkdown(registry);

        List<String> csvLines = csv.lines().toList();
        List<String> markdownLines = markdown.lines().toList();

        assertEquals(ModuleRegistry.EXPECTED_MODULE_COUNT + 1, csvLines.size());
        assertEquals(String.join(",", ModuleMatrixWriter.COLUMNS), csvLines.getFirst());
        assertEquals(ModuleRegistry.EXPECTED_MODULE_COUNT + 2, markdownLines.size());
        assertEquals("|" + String.join("|", ModuleMatrixWriter.COLUMNS) + "|", markdownLines.getFirst());

        for (String line : csvLines.subList(1, csvLines.size())) {
            assertFalse(line.isBlank());
            assertEquals(ModuleMatrixWriter.COLUMNS.size(), countCsvColumns(line));
        }
    }

    @Test
    void checkedInDocsMatchGeneratedOutputs() throws Exception {
        ModuleRegistry registry = ModuleRegistry.instance();
        Path csvPath = Path.of("docs/testing/MODULE_MATRIX.csv");
        Path markdownPath = Path.of("docs/testing/MODULE_MATRIX.md");

        assertTrue(Files.exists(csvPath), "missing " + csvPath);
        assertTrue(Files.exists(markdownPath), "missing " + markdownPath);

        assertLinesMatch(
                ModuleMatrixWriter.toCsv(registry).lines().toList(),
                Files.readString(csvPath).lines().toList());
        assertLinesMatch(
                ModuleMatrixWriter.toMarkdown(registry).lines().toList(),
                Files.readString(markdownPath).lines().toList());
    }

    private static int countCsvColumns(String line) {
        int columns = 1;
        boolean quoted = false;
        for (int index = 0; index < line.length(); index += 1) {
            char character = line.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (character == ',' && !quoted) {
                columns += 1;
            }
        }
        return columns;
    }
}
