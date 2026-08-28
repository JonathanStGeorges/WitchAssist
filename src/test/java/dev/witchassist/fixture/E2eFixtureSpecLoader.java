package dev.witchassist.fixture;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

final class E2eFixtureSpecLoader {
    private E2eFixtureSpecLoader() {
    }

    static E2eFixtureSpec load(String resourcePath) {
        Properties properties = new Properties();
        try (InputStream stream = E2eFixtureSpecLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalArgumentException("Missing fixture resource: " + resourcePath);
            }
            properties.load(stream);
        } catch (IOException error) {
            throw new UncheckedIOException("Failed to load fixture resource: " + resourcePath, error);
        }

        int declaredStepCount = Integer.parseInt(require(properties, "fixture.sequence.count"));
        List<FixtureStepSpec> steps = new ArrayList<>();
        for (int index = 1; index <= declaredStepCount; index++) {
            String prefix = "step." + padded(index) + ".";
            steps.add(new FixtureStepSpec(
                    index,
                    require(properties, prefix + "name"),
                    require(properties, prefix + "action"),
                    csvSet(require(properties, prefix + "covers"))));
        }

        List<FaultInjectionSpec> faults = csvList(require(properties, "faults")).stream()
                .map(name -> new FaultInjectionSpec(
                        name,
                        require(properties, "fault." + name + ".trigger"),
                        csvSet(require(properties, "fault." + name + ".invariants"))))
                .toList();

        List<ExternalSlotSpec> externalSlots = csvList(require(properties, "external.slots")).stream()
                .map(name -> new ExternalSlotSpec(
                        name,
                        require(properties, "external.slot." + name + ".kind"),
                        Boolean.parseBoolean(require(properties, "external.slot." + name + ".requiredForLiveExecution")),
                        require(properties, "external.slot." + name + ".resolutionStatus"),
                        properties.getProperty("external.slot." + name + ".resolvedIdentifier", ""),
                        require(properties, "external.slot." + name + ".resolutionHint")))
                .toList();

        return new E2eFixtureSpec(
                require(properties, "schema.version"),
                require(properties, "fixture.id"),
                require(properties, "fixture.execution.status"),
                declaredStepCount,
                csvSet(require(properties, "fixture.requiredCoverageTags")),
                csvSet(require(properties, "fixture.supportedFaultInvariants")),
                steps,
                faults,
                externalSlots);
    }

    private static String require(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required fixture property: " + key);
        }
        return value.trim();
    }

    private static List<String> csvList(String value) {
        return value.isBlank()
                ? List.of()
                : List.of(value.split(",")).stream()
                        .map(String::trim)
                        .filter(token -> !token.isEmpty())
                        .toList();
    }

    private static Set<String> csvSet(String value) {
        return new LinkedHashSet<>(csvList(value));
    }

    private static String padded(int index) {
        return index < 10 ? "0" + index : Integer.toString(index);
    }
}
