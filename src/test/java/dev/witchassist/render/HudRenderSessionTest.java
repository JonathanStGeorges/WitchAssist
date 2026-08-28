package dev.witchassist.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class HudRenderSessionTest {
    @Test
    void restoresCapturedGraphicsStateWhenSessionCloses() {
        FakeGraphicsStateAccess graphicsState = new FakeGraphicsStateAccess();
        graphicsState.state.put("blend", "enabled");
        HudOwnerContract owner = new HudOwnerContract("overlay.status", HudOverlayAnchor.TOP_RIGHT, HudVisibility.GAMEPLAY_ONLY, 3);

        HudRenderSession session = HudRenderSession.begin(owner, graphicsState);
        graphicsState.state.put("blend", "disabled");

        session.close();

        assertEquals(Map.of("blend", "enabled"), graphicsState.state);
        assertEquals(1, graphicsState.restoreCount);
    }

    @Test
    void enforcesBudgetsAndCarriesOwnerAnchorMetadataIntoAllocations() {
        FakeGraphicsStateAccess graphicsState = new FakeGraphicsStateAccess();
        HudOwnerContract owner = new HudOwnerContract("overlay.modules", HudOverlayAnchor.CENTER_TOP, HudVisibility.ALWAYS, 2);

        try (HudRenderSession session = HudRenderSession.begin(owner, graphicsState)) {
            HudRenderSession.RenderAllocation first = session.allocate("module-list");

            assertEquals("overlay.modules", first.ownerId());
            assertEquals(HudOverlayAnchor.CENTER_TOP, first.anchor());
            assertEquals(HudVisibility.ALWAYS, first.visibility());
            assertEquals(1, first.remainingTargets());

            session.allocate("module-details");
            RenderTargetBudget.RenderBudgetExceededException exception =
                    assertThrows(RenderTargetBudget.RenderBudgetExceededException.class, () -> session.allocate("overflow"));
            assertTrue(exception.getMessage().contains("Render budget exceeded"));
        }
    }

    @Test
    void closingTwiceIsSafeAndFurtherAllocationsAreRejected() {
        FakeGraphicsStateAccess graphicsState = new FakeGraphicsStateAccess();
        HudOwnerContract owner = new HudOwnerContract("overlay.build", HudOverlayAnchor.BOTTOM_LEFT, HudVisibility.DEBUG_ONLY, 1);
        HudRenderSession session = HudRenderSession.begin(owner, graphicsState);

        session.close();
        session.close();

        assertEquals(1, graphicsState.restoreCount);
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> session.allocate("late-target"));
        assertEquals("HUD render session is already closed", exception.getMessage());
    }

    private static final class FakeGraphicsStateAccess implements GraphicsStateAccess {
        private Map<String, String> state = new LinkedHashMap<>();
        private int restoreCount;

        @Override
        public GraphicsStateSnapshot snapshot() {
            return new GraphicsStateSnapshot(state);
        }

        @Override
        public void restore(GraphicsStateSnapshot snapshot) {
            this.state = new LinkedHashMap<>(snapshot.values());
            restoreCount++;
        }
    }
}
