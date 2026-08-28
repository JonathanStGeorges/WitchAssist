package dev.witchassist.automation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public final class BuildPlanner {
    private static final Comparator<BuildBlock> READY_ORDER = Comparator
            .comparing(BuildBlock::placementMode)
            .thenComparing(BuildBlock::id);

    public BuildPlan plan(Collection<BuildBlock> requestedBlocks, WorkContext workContext) {
        workContext.consumeStep();
        Map<String, BuildBlock> blocksById = new HashMap<>();
        for (BuildBlock block : requestedBlocks) {
            blocksById.put(block.id(), block);
        }

        Map<String, Integer> indegree = new HashMap<>();
        Map<String, List<String>> dependents = new HashMap<>();
        for (BuildBlock block : requestedBlocks) {
            int internalSupports = 0;
            for (String supportId : block.supportIds()) {
                if (blocksById.containsKey(supportId)) {
                    internalSupports++;
                    dependents.computeIfAbsent(supportId, ignored -> new ArrayList<>()).add(block.id());
                }
            }
            indegree.put(block.id(), internalSupports);
        }

        PriorityQueue<BuildBlock> ready = new PriorityQueue<>(READY_ORDER);
        for (BuildBlock block : requestedBlocks) {
            if (indegree.get(block.id()) == 0) {
                ready.add(block);
            }
        }

        List<BuildBlock> ordered = new ArrayList<>();
        while (!ready.isEmpty()) {
            BuildBlock next = ready.remove();
            ordered.add(next);
            for (String dependentId : dependents.getOrDefault(next.id(), List.of())) {
                int remaining = indegree.compute(dependentId, (ignored, value) -> value - 1);
                if (remaining == 0) {
                    ready.add(blocksById.get(dependentId));
                }
            }
        }

        if (ordered.size() != requestedBlocks.size()) {
            throw new IllegalArgumentException("Build dependencies contain a cycle");
        }
        return new BuildPlan(ordered);
    }
}
