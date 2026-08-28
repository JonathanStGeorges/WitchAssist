package dev.witchassist.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

record GuiPairwiseCase(Resolution resolution, int minecraftGuiScale, double witchAssistScale) {
    GuiPairwiseCase {
        Objects.requireNonNull(resolution, "resolution");
    }
}

final class PairwiseGenerator {
    private PairwiseGenerator() {
    }

    static <T> List<List<T>> generate(List<? extends List<? extends T>> factors) {
        Objects.requireNonNull(factors, "factors");
        if (factors.size() < 2) {
            throw new IllegalArgumentException("Pairwise generation requires at least two factors");
        }

        List<List<T>> normalised = new ArrayList<>();
        for (List<? extends T> factor : factors) {
            List<T> copy = List.copyOf(Objects.requireNonNull(factor, "factor"));
            if (copy.isEmpty()) {
                throw new IllegalArgumentException("Factor cannot be empty");
            }
            normalised.add(copy);
        }

        List<int[]> candidates = enumerateCandidates(normalised);
        Set<PairKey> uncoveredPairs = new LinkedHashSet<>();
        for (int left = 0; left < normalised.size(); left++) {
            for (int right = left + 1; right < normalised.size(); right++) {
                for (int leftIndex = 0; leftIndex < normalised.get(left).size(); leftIndex++) {
                    for (int rightIndex = 0; rightIndex < normalised.get(right).size(); rightIndex++) {
                        uncoveredPairs.add(new PairKey(left, leftIndex, right, rightIndex));
                    }
                }
            }
        }

        List<List<T>> selected = new ArrayList<>();
        while (!uncoveredPairs.isEmpty()) {
            int[] bestCandidate = null;
            int bestCoverage = -1;
            for (int[] candidate : candidates) {
                int coverage = coverage(candidate, uncoveredPairs);
                if (coverage > bestCoverage || (coverage == bestCoverage && lexicographicallyLess(candidate, bestCandidate))) {
                    bestCoverage = coverage;
                    bestCandidate = candidate;
                }
            }
            if (bestCandidate == null || bestCoverage <= 0) {
                throw new IllegalStateException("Pairwise search stalled before covering all pairs");
            }
            selected.add(materialise(normalised, bestCandidate));
            removeCovered(bestCandidate, uncoveredPairs);
        }
        return List.copyOf(selected);
    }

    static List<GuiPairwiseCase> generateDefaultCases() {
        List<List<?>> factors = List.of(
                GuiResolutionCatalog.requestedResolutions(),
                GuiScaleCatalog.minecraftGuiScales(),
                GuiScaleCatalog.witchAssistScales());
        List<List<Object>> raw = generate(unsafeCast(factors));
        List<GuiPairwiseCase> result = new ArrayList<>(raw.size());
        for (List<Object> entry : raw) {
            result.add(new GuiPairwiseCase((Resolution) entry.get(0), (Integer) entry.get(1), (Double) entry.get(2)));
        }
        return List.copyOf(result);
    }

    private static <T> List<int[]> enumerateCandidates(List<List<T>> factors) {
        List<int[]> candidates = new ArrayList<>();
        int[] indices = new int[factors.size()];
        enumerateRecursive(factors, 0, indices, candidates);
        return candidates;
    }

    private static <T> void enumerateRecursive(List<List<T>> factors, int depth, int[] indices, List<int[]> output) {
        if (depth == factors.size()) {
            output.add(indices.clone());
            return;
        }
        for (int i = 0; i < factors.get(depth).size(); i++) {
            indices[depth] = i;
            enumerateRecursive(factors, depth + 1, indices, output);
        }
    }

    private static <T> int coverage(int[] candidate, Set<PairKey> uncoveredPairs) {
        int coverage = 0;
        for (int left = 0; left < candidate.length; left++) {
            for (int right = left + 1; right < candidate.length; right++) {
                if (uncoveredPairs.contains(new PairKey(left, candidate[left], right, candidate[right]))) {
                    coverage++;
                }
            }
        }
        return coverage;
    }

    private static void removeCovered(int[] candidate, Set<PairKey> uncoveredPairs) {
        for (int left = 0; left < candidate.length; left++) {
            for (int right = left + 1; right < candidate.length; right++) {
                uncoveredPairs.remove(new PairKey(left, candidate[left], right, candidate[right]));
            }
        }
    }

    private static <T> List<T> materialise(List<List<T>> factors, int[] candidate) {
        List<T> materialised = new ArrayList<>(candidate.length);
        for (int i = 0; i < candidate.length; i++) {
            materialised.add(factors.get(i).get(candidate[i]));
        }
        return Collections.unmodifiableList(materialised);
    }

    private static boolean lexicographicallyLess(int[] left, int[] right) {
        if (right == null) {
            return true;
        }
        for (int i = 0; i < left.length; i++) {
            int comparison = Integer.compare(left[i], right[i]);
            if (comparison != 0) {
                return comparison < 0;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static <T> List<? extends List<? extends T>> unsafeCast(List<List<?>> factors) {
        return (List<? extends List<? extends T>>) (List<?>) factors;
    }

    private record PairKey(int leftFactor, int leftIndex, int rightFactor, int rightIndex) {
    }
}

