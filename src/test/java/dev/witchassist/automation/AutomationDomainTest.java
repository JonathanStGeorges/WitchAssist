package dev.witchassist.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AutomationDomainTest {
    private static WorkContext workContext() {
        return new WorkContext(WorkBudget.unlimited(), CancellationToken.active());
    }

    @Test
    void projectPhaseEngineHoldsOnMissingCheckpointAndThenSkipsToRemainingWork() {
        ProjectPhaseEngine engine = new ProjectPhaseEngine();
        WorkContext workContext = workContext();

        PhaseDecision blocked = engine.advance(new ProjectState(
                ProjectPhase.ACQUIRE_RESOURCES,
                Set.of(),
                true,
                true,
                false,
                false,
                true,
                false,
                false,
                false
        ), workContext);

        assertEquals(ProjectPhase.ACQUIRE_RESOURCES, blocked.phase());
        assertEquals(List.of("resources-secured"), blocked.requiredCheckpoints());

        PhaseDecision advanced = engine.advance(new ProjectState(
                ProjectPhase.ACQUIRE_RESOURCES,
                Set.of("resources-secured", "pickup-confirmed"),
                false,
                false,
                false,
                false,
                true,
                false,
                false,
                false
        ), workContext);

        assertEquals(ProjectPhase.BUILD_STRUCTURE, advanced.phase());
        assertEquals(List.of("build-complete"), advanced.requiredCheckpoints());
    }

    @Test
    void pickupConfirmationRequiresStableOrClearedObservation() {
        PickupConfirmationEngine engine = new PickupConfirmationEngine();
        PickupSequence start = PickupSequence.start(10, 2, 5, 2);

        PickupSequence first = engine.observe(start, new PickupObservation(12, true), workContext());
        PickupSequence second = engine.observe(first, new PickupObservation(12, true), workContext());

        assertEquals(PickupStatus.OBSERVED_INCREASE, first.status());
        assertEquals(PickupStatus.CONFIRMED, second.status());
    }

    @Test
    void resourceRankingFiltersUnloadedTargetsAndHonorsScanBound() {
        ResourceTargetRanker ranker = new ResourceTargetRanker();
        ResourceTargetRanking ranking = ranker.rank(
                List.of(
                        new ResourceTarget("a", 8, 4, true, 2, false),
                        new ResourceTarget("b", 20, 1, false, 0, true),
                        new ResourceTarget("c", 6, 2, true, 1, true)
                ),
                new ResourceScanSpec(true, 2, 5),
                workContext()
        );

        assertEquals(2, ranking.scannedTargets());
        assertTrue(ranking.scanLimitReached());
        assertIterableEquals(List.of("a"), ranking.rankedTargets().stream().map(ResourceTarget::id).toList());
    }

    @Test
    void recipePlannerAvoidsCyclesWhenAlternativeExists() {
        RecipeGraph graph = new RecipeGraph(List.of(
                new RecipeDefinition("plank_from_stick", "plank", 1, List.of(new RecipeIngredient("stick", 2))),
                new RecipeDefinition("plank_from_log", "plank", 4, List.of(new RecipeIngredient("log", 1))),
                new RecipeDefinition("stick_from_plank", "stick", 4, List.of(new RecipeIngredient("plank", 1)))
        ));

        RecipePlan plan = new RecipePlanner().plan(
                graph,
                new RecipeRequest("plank", 4, Map.of("log", 1), Map.of(), Map.of()),
                workContext()
        );

        assertEquals(Map.of(), plan.baseRequirements());
        assertEquals(Map.of("plank_from_log", 1), plan.recipeRuns());
    }

    @Test
    void recipePlannerSupportsPinningRoundingAndReservations() {
        RecipeGraph graph = new RecipeGraph(List.of(
                new RecipeDefinition("torch", "torch", 4, List.of(
                        new RecipeIngredient("coal", 1),
                        new RecipeIngredient("stick", 1)
                )),
                new RecipeDefinition("stick", "stick", 4, List.of(new RecipeIngredient("plank", 2))),
                new RecipeDefinition("plank", "plank", 4, List.of(new RecipeIngredient("log", 1)))
        ));

        RecipePlan plan = new RecipePlanner().plan(
                graph,
                new RecipeRequest(
                        "torch",
                        5,
                        Map.of("coal", 1, "log", 1),
                        Map.of("log", 1),
                        Map.of("stick", "stick", "plank", "plank")
                ),
                workContext()
        );

        assertEquals(Map.of("coal", 1, "log", 1), plan.baseRequirements());
        assertEquals(Map.of("torch", 2, "stick", 1, "plank", 1), plan.recipeRuns());
        assertEquals(2, plan.remainingInventory().get("stick"));
        assertEquals(2, plan.remainingInventory().get("plank"));
    }

    @Test
    void pinnedCycleIsReported() {
        RecipeGraph graph = new RecipeGraph(List.of(
                new RecipeDefinition("plank_from_stick", "plank", 1, List.of(new RecipeIngredient("stick", 2))),
                new RecipeDefinition("stick_from_plank", "stick", 4, List.of(new RecipeIngredient("plank", 1)))
        ));

        assertThrows(RecipeCycleException.class, () -> new RecipePlanner().plan(
                graph,
                new RecipeRequest("plank", 1, Map.of(), Map.of(), Map.of("plank", "plank_from_stick")),
                workContext()
        ));
    }

    @Test
    void processingPlannerCalculatesFuelAndDelayedJobs() {
        ProcessingPlan plan = new ProcessingPlanner().plan(
                List.of(new ProcessingRecipe("smelt_iron", "iron_ore", 1, "iron_ingot", 1, 200)),
                List.of(new ProcessingOrder("smelt_iron", 3)),
                Map.of("iron_ore", 2),
                new FuelSpec("coal", 1600),
                workContext()
        );

        assertEquals(1, plan.requiredFuelUnits());
        assertEquals(400, plan.requiredFuelTicks());
        assertEquals(new ProcessingJobPlan("smelt_iron", 3, 2, 1, 2), plan.jobPlans().getFirst());
    }

    @Test
    void buildPlannerOrdersSupportsBeforeAttachmentsAndBlockStatesCompareByContent() {
        BuildPlanner planner = new BuildPlanner();
        BuildBlock support = new BuildBlock(
                "wall",
                new BlockStateSpec("stone", Map.of("facing", "north", "lit", "false")),
                Set.of(),
                PlacementMode.DIRECT
        );
        BuildBlock attachment = new BuildBlock(
                "torch",
                new BlockStateSpec("wall_torch", Map.of("facing", "north")),
                Set.of("wall"),
                PlacementMode.DIRECT
        );

        BuildPlan plan = planner.plan(List.of(attachment, support), workContext());

        assertIterableEquals(List.of("wall", "torch"), plan.orderedBlocks().stream().map(BuildBlock::id).toList());
        assertEquals(
                new BlockStateSpec("stone", Map.of("lit", "false", "facing", "north")),
                support.desiredState()
        );
    }

    @Test
    void repairPolicyIsConservativeAboutNonCriticalRepairs() {
        RepairPolicy policy = new RepairPolicy(40, 10, 3);

        assertEquals(
                RepairDisposition.REPAIR_NOW,
                policy.classify(new ItemCondition("pickaxe", 20, true, true, 2, 5, true))
        );
        assertEquals(
                RepairDisposition.DEFER,
                policy.classify(new ItemCondition("shovel", 20, true, false, 2, 5, true))
        );
        assertEquals(
                RepairDisposition.REPLACE,
                policy.classify(new ItemCondition("boots", 5, false, true, 0, 1, true))
        );
    }

    @Test
    void depositPlannerPreservesReservedItemsAndFallsBackToNextTarget() {
        DepositPlan plan = new DepositPlanner().plan(
                "cobblestone",
                10,
                3,
                List.of(
                        new DepositTarget("primary", 0, true, 0, Set.of("cobblestone")),
                        new DepositTarget("secondary", 4, true, 1, Set.of("cobblestone")),
                        new DepositTarget("overflow", 10, true, 2, Set.of())
                ),
                workContext()
        );

        assertEquals(3, plan.preservedUnits());
        assertEquals(7, plan.depositedUnits());
        assertEquals(3, plan.carriedUnits());
        assertEquals(List.of(
                new DepositAllocation("secondary", 4),
                new DepositAllocation("overflow", 3)
        ), plan.allocations());
    }

    @Test
    void navigationBoundsScaleWithPlayerProfile() {
        NavigationPlanner planner = new NavigationPlanner();
        NavigationBounds standard = planner.boundsForPosition(
                0.0,
                64.0,
                0.0,
                new NavigationProfile(0.6, 1.8, 0.6),
                0.1,
                0.2,
                workContext()
        );
        NavigationBounds large = planner.boundsForPosition(
                0.0,
                64.0,
                0.0,
                new NavigationProfile(1.4, 2.5, 0.6),
                0.1,
                0.2,
                workContext()
        );

        assertTrue(large.width() > standard.width());
        assertTrue(large.height() > standard.height());
    }

    @Test
    void workContextEnforcesBudgetsAndCancellation() {
        WorkContext limited = new WorkContext(new WorkBudget(1, 1, 1), CancellationToken.active());
        limited.consumeStep();
        assertThrows(BudgetExceededException.class, limited::consumeStep);

        CancellationToken cancelled = CancellationToken.active();
        cancelled.cancel();
        WorkContext cancelledContext = new WorkContext(WorkBudget.unlimited(), cancelled);
        assertThrows(WorkCancelledException.class, cancelledContext::consumeStep);
    }
}
