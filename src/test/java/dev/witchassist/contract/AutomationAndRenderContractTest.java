package dev.witchassist.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.witchassist.automation.BudgetExceededException;
import dev.witchassist.automation.CancellationToken;
import dev.witchassist.automation.FuelSpec;
import dev.witchassist.automation.ProcessingOrder;
import dev.witchassist.automation.ProcessingPlanner;
import dev.witchassist.automation.ProcessingRecipe;
import dev.witchassist.automation.ResourceScanSpec;
import dev.witchassist.automation.ResourceTarget;
import dev.witchassist.automation.ResourceTargetRanker;
import dev.witchassist.automation.WorkBudget;
import dev.witchassist.automation.WorkContext;
import dev.witchassist.render.GraphicsStateAccess;
import dev.witchassist.render.GraphicsStateSnapshot;
import dev.witchassist.render.HudOverlayAnchor;
import dev.witchassist.render.HudOwnerContract;
import dev.witchassist.render.HudRenderSession;
import dev.witchassist.render.HudVisibility;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AutomationAndRenderContractTest {
    @Test
    void resourceRankingFailsWhenRequestedScanCountExceedsBudget() {
        WorkContext limitedContext = new WorkContext(new WorkBudget(4, 1, 4), CancellationToken.active());

        assertThrows(BudgetExceededException.class, () -> new ResourceTargetRanker().rank(
                List.of(
                        new ResourceTarget("a", 4, 1, true, 0, true),
                        new ResourceTarget("b", 5, 1, true, 0, true)
                ),
                new ResourceScanSpec(true, 2, 16),
                limitedContext
        ));
    }

    @Test
    void processingPlannerFailsWhenOrdersExceedStepBudget() {
        WorkContext limitedContext = new WorkContext(new WorkBudget(1, 4, 4), CancellationToken.active());

        assertThrows(BudgetExceededException.class, () -> new ProcessingPlanner().plan(
                List.of(new ProcessingRecipe("smelt", "ore", 1, "ingot", 1, 200)),
                List.of(new ProcessingOrder("smelt", 1), new ProcessingOrder("smelt", 1)),
                Map.of("ore", 2),
                new FuelSpec("coal", 1600),
                limitedContext
        ));
    }

    @Test
    void renderSessionRestoresSnapshotValuesTakenBeforeSourceMutation() {
        MutableGraphicsStateAccess graphicsState = new MutableGraphicsStateAccess();
        graphicsState.state.put("blend", "enabled");
        graphicsState.state.put("depth", "disabled");

        HudRenderSession session = HudRenderSession.begin(
                new HudOwnerContract("overlay.contract", HudOverlayAnchor.TOP_LEFT, HudVisibility.ALWAYS, 1),
                graphicsState
        );
        graphicsState.state.put("blend", "mutated");
        graphicsState.state.put("depth", "mutated");

        session.close();

        assertEquals(Map.of("blend", "enabled", "depth", "disabled"), graphicsState.state);
    }

    private static final class MutableGraphicsStateAccess implements GraphicsStateAccess {
        private Map<String, String> state = new LinkedHashMap<>();

        @Override
        public GraphicsStateSnapshot snapshot() {
            return new GraphicsStateSnapshot(state);
        }

        @Override
        public void restore(GraphicsStateSnapshot snapshot) {
            this.state = new LinkedHashMap<>(snapshot.values());
        }
    }
}
