package dev.witchassist.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ModuleMatrixWriter {
    public static final String DEFAULT_STATE = "DISABLED";
    public static final String CONTRACT_PASS = "CONTRACT_PASS";
    public static final String BLOCKED = "BLOCKED";
    public static final String EVIDENCE_FILES = String.join("; ",
            "src/test/java/dev/witchassist/core/ModuleInventoryTest.java",
            "src/test/java/dev/witchassist/core/ModuleLifecycleTest.java",
            "src/test/java/dev/witchassist/core/ModuleMatrixWriterTest.java");
    public static final List<String> COLUMNS = List.of(
            "module",
            "category",
            "execution owner",
            "default state",
            "settings tested",
            "enable result",
            "active-behaviour result",
            "disable result",
            "cleanup result",
            "error-path result",
            "full-modpack result",
            "evidence files",
            "final result");

    private ModuleMatrixWriter() {
    }

    public static List<ModuleMatrixRow> rows(ModuleRegistry registry) {
        return registry.registrations().stream()
                .map(ModuleRegistry.ModuleRegistration::descriptor)
                .map(ModuleMatrixWriter::toRow)
                .toList();
    }

    public static String toCsv(ModuleRegistry registry) {
        StringBuilder builder = new StringBuilder(String.join(",", COLUMNS)).append('\n');
        for (ModuleMatrixRow row : rows(registry)) {
            builder.append(csv(row.module())).append(',')
                    .append(csv(row.category())).append(',')
                    .append(csv(row.executionOwner())).append(',')
                    .append(csv(row.defaultState())).append(',')
                    .append(csv(row.settingsTested())).append(',')
                    .append(csv(row.enableResult())).append(',')
                    .append(csv(row.activeBehaviourResult())).append(',')
                    .append(csv(row.disableResult())).append(',')
                    .append(csv(row.cleanupResult())).append(',')
                    .append(csv(row.errorPathResult())).append(',')
                    .append(csv(row.fullModpackResult())).append(',')
                    .append(csv(row.evidenceFiles())).append(',')
                    .append(csv(row.finalResult())).append('\n');
        }
        return builder.toString();
    }

    public static String toMarkdown(ModuleRegistry registry) {
        StringBuilder builder = new StringBuilder();
        builder.append('|').append(String.join("|", COLUMNS)).append('|').append('\n');
        builder.append('|');
        for (int index = 0; index < COLUMNS.size(); index += 1) {
            builder.append("---|");
        }
        builder.append('\n');
        for (ModuleMatrixRow row : rows(registry)) {
            builder.append('|')
                    .append(markdown(row.module())).append('|')
                    .append(markdown(row.category())).append('|')
                    .append(markdown(row.executionOwner())).append('|')
                    .append(markdown(row.defaultState())).append('|')
                    .append(markdown(row.settingsTested())).append('|')
                    .append(markdown(row.enableResult())).append('|')
                    .append(markdown(row.activeBehaviourResult())).append('|')
                    .append(markdown(row.disableResult())).append('|')
                    .append(markdown(row.cleanupResult())).append('|')
                    .append(markdown(row.errorPathResult())).append('|')
                    .append(markdown(row.fullModpackResult())).append('|')
                    .append(markdown(row.evidenceFiles())).append('|')
                    .append(markdown(row.finalResult())).append('|')
                    .append('\n');
        }
        return builder.toString();
    }

    public static void writeDefaultFiles(ModuleRegistry registry, Path repositoryRoot) {
        Path docsRoot = repositoryRoot.resolve("docs/testing");
        try {
            Files.createDirectories(docsRoot);
            Files.writeString(docsRoot.resolve("MODULE_MATRIX.csv"), toCsv(registry));
            Files.writeString(docsRoot.resolve("MODULE_MATRIX.md"), toMarkdown(registry));
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to write module matrix files", exception);
        }
    }

    public static void main(String[] args) {
        Path repositoryRoot = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        writeDefaultFiles(ModuleRegistry.instance(), repositoryRoot);
    }

    private static ModuleMatrixRow toRow(ModuleDescriptor descriptor) {
        return new ModuleMatrixRow(
                descriptor.name(),
                descriptor.category().displayName(),
                descriptor.ownerId(),
                DEFAULT_STATE,
                BLOCKED,
                CONTRACT_PASS,
                BLOCKED,
                CONTRACT_PASS,
                CONTRACT_PASS,
                CONTRACT_PASS,
                BLOCKED,
                EVIDENCE_FILES,
                BLOCKED);
    }

    private static String csv(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private static String markdown(String value) {
        return value.replace("|", "\\|");
    }

    public record ModuleMatrixRow(
            String module,
            String category,
            String executionOwner,
            String defaultState,
            String settingsTested,
            String enableResult,
            String activeBehaviourResult,
            String disableResult,
            String cleanupResult,
            String errorPathResult,
            String fullModpackResult,
            String evidenceFiles,
            String finalResult) {
    }
}
