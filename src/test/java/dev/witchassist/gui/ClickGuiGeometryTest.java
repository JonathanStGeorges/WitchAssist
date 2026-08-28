package dev.witchassist.gui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClickGuiGeometryTest {
    @Test
    void viewportConvertsBetweenFramebufferAndUiUnits() {
        GuiViewport viewport = new GuiViewport(1920, 1080, 2, 1.5);

        assertAll(
                () -> assertEquals(3.0, viewport.effectiveScale(), 0.0001),
                () -> assertEquals(640.0, viewport.uiWidth(), 0.0001),
                () -> assertEquals(360.0, viewport.uiHeight(), 0.0001),
                () -> assertEquals(32.0, viewport.screenToUi(96.0), 0.0001),
                () -> assertEquals(96.0, viewport.uiToScreen(32.0), 0.0001));
    }

    @Test
    void autoGuiScaleFallsBackToSafeMinimum() {
        GuiViewport viewport = new GuiViewport(640, 360, 0, 1.0);

        assertEquals(1, viewport.effectiveMinecraftGuiScale());
        assertEquals(640.0, viewport.uiWidth(), 0.0001);
    }

    @Test
    void scissorIsClippedAndValid() {
        GuiViewport viewport = new GuiViewport(1280, 720, 2, 1.25);
        GuiScissor scissor = viewport.toScissor(new GuiRect(10.0, 15.0, 800.0, 400.0));

        assertAll(
                () -> assertTrue(scissor.isValid()),
                () -> assertTrue(scissor.width() > 0),
                () -> assertTrue(scissor.height() > 0));
    }

    @Test
    void savedLayoutSanitisesDuplicateEntries() {
        SavedPanelLayout a = new SavedPanelLayout("panel-a", 10.0, 10.0, 120.0, 160.0, false, 0.0, 0, List.of("m1"));
        SavedPanelLayout duplicate = new SavedPanelLayout("panel-a", 20.0, 20.0, 120.0, 160.0, true, 2.0, 1, List.of("m2"));
        SavedGuiLayout layout = new SavedGuiLayout(1, "profile-a", "search", true, List.of("fav", "fav", "other"), List.of(a, duplicate));

        SavedGuiLayout sanitised = layout.sanitise();
        assertAll(
                () -> assertEquals(List.of("fav", "other"), sanitised.favoriteModuleIds()),
                () -> assertEquals(1, sanitised.panels().size()),
                () -> assertEquals(a, sanitised.panels().get(0)),
                () -> assertEquals("profile-a", sanitised.selectedProfileId()),
                () -> assertEquals("search", sanitised.searchQuery()));
    }

    @Test
    void layoutEngineRecoversInvalidSavedPositionsAndKeepsHitboxesAligned() {
        GuiLayoutSnapshot snapshot = layoutSnapshot(
                new GuiViewport(1920, 1080, 2, 1.0),
                new GuiRuntimeState(
                        "alpha",
                        true,
                        "default",
                        Set.of("alpha-module"),
                        Set.of(),
                        Set.of("alpha-module"),
                        "panel-automation",
                        Optional.of(new GuiPoint(1500.0, 900.0)),
                        Optional.of(new GuiSize(160.0, 72.0)),
                        Optional.of(new GuiSize(180.0, 100.0))),
                List.of(
                        toolbarPanel(),
                        panel("panel-automation", List.of(
                                module("alpha-module", "Alpha Module", "automation", "Alpha does a long and descriptive thing", 3, true),
                                module("beta-module", "Beta Module", "automation", "Beta handles backups", 0, false),
                                module("gamma-module", "Gamma Module", "automation", "Gamma handles overflow", 1, true)),
                                true),
                        panel("panel-world", List.of(
                                module("world-one", "World One", "world", "World one", 2, true),
                                module("world-two", "World Two", "world", "World two", 2, true)),
                                false)),
                new SavedGuiLayout(
                        1,
                        "default",
                        "",
                        false,
                        List.of(),
                        List.of(
                                new SavedPanelLayout("toolbar", -999.0, -999.0, 40.0, 40.0, false, 0.0, 0, List.of()),
                                new SavedPanelLayout("panel-automation", 4000.0, 4000.0, 20.0, 20.0, true, 999.0, 0, List.of("alpha-module")),
                                new SavedPanelLayout("panel-world", 12.0, 12.0, 120.0, 180.0, false, 4.0, 0, List.of()))));

        GuiPanelFrame toolbar = frame(snapshot, "toolbar");
        GuiPanelFrame automation = frame(snapshot, "panel-automation");
        GuiPanelFrame world = frame(snapshot, "panel-world");

        assertAll(
                () -> assertTrue(snapshot.zOrder().get(snapshot.zOrder().size() - 1).equals("panel-automation")),
                () -> assertTrue(snapshot.tooltipBounds().isPresent()),
                () -> assertTrue(snapshot.modalBounds().isPresent()),
                () -> assertTrue(automation.bounds().width() >= 112.0),
                () -> assertTrue(automation.bounds().height() >= 78.0),
                () -> assertTrue(toolbar.headerHitbox().contains(toolbar.collapseHitbox())),
                () -> assertTrue(toolbar.searchHitbox().width() > 0.0),
                () -> assertTrue(toolbar.searchHitbox().height() > 0.0),
                () -> assertTrue(world.scrollExtent() >= 0.0),
                () -> assertTrue(automation.moduleFrames().size() <= 3),
                () -> assertTrue(automation.scissor().isValid()),
                () -> assertEquals(automation.moduleFrames().get(0).hitbox(), automation.moduleFrames().get(0).rowBounds()),
                () -> assertTrue(automation.moduleFrames().stream()
                        .anyMatch(module -> automation.contentBounds().intersects(module.rowBounds())
                                || automation.contentBounds().intersects(module.settingsBounds()))),
                () -> assertTrue(automation.bounds().contains(automation.headerHitbox())),
                () -> assertFalse(automation.bounds().contains(new GuiRect(-1.0, -1.0, 1.0, 1.0))),
                () -> assertTrue(snapshot.effectiveLayout().panels().stream().anyMatch(panel -> panel.panelId().equals("panel-automation"))));
    }

    @Test
    void layoutEngineFiltersSearchAndFavourites() {
        GuiLayoutSnapshot snapshot = layoutSnapshot(
                new GuiViewport(1600, 900, 2, 1.0),
                new GuiRuntimeState(
                        "alpha",
                        true,
                        "default",
                        Set.of("alpha-module"),
                        Set.of(),
                        Set.of(),
                        "",
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()),
                List.of(
                        toolbarPanel(),
                        panel("panel-automation", List.of(
                                module("alpha-module", "Alpha Module", "automation", "Alpha description", 2, true),
                                module("beta-module", "Beta Module", "automation", "Beta description", 2, true)),
                                false)),
                SavedGuiLayout.empty());

        GuiPanelFrame automation = frame(snapshot, "panel-automation");
        assertAll(
                () -> assertEquals(1, automation.moduleFrames().size()),
                () -> assertEquals("alpha-module", automation.moduleFrames().get(0).id()),
                () -> assertTrue(automation.moduleFrames().get(0).favourite()),
                () -> assertTrue(snapshot.zOrder().contains("toolbar")),
                () -> assertNotNull(snapshot.effectiveLayout()));
    }

    @Test
    void tooltipAndModalStayContained() {
        GuiViewport viewport = new GuiViewport(2560, 1440, 3, 1.25);
        GuiLayoutPolicy policy = GuiLayoutPolicy.standard();
        GuiRect tooltip = GuiLayoutEngine.placeTooltip(viewport, new GuiPoint(1200.0, 760.0), new GuiSize(500.0, 160.0), policy);
        GuiRect modal = GuiLayoutEngine.placeModal(viewport, new GuiSize(600.0, 320.0), policy);

        assertAll(
                () -> assertTrue(viewport.uiBounds().contains(tooltip)),
                () -> assertTrue(viewport.uiBounds().contains(modal)),
                () -> assertTrue(tooltip.width() > 0.0),
                () -> assertTrue(modal.height() > 0.0));
    }

    @Test
    void ellipsisFitsWithinRequestedWidth() {
        String shortened = GuiTextLayout.ellipsize("abcdefg", 12.0, GuiTextWidthMeasurer.monospace(2.0));

        assertEquals("abc...", shortened);
    }

    @Test
    void pairwiseCasesAreDeterministicAndCoverAllPairs() {
        List<GuiPairwiseCase> first = PairwiseGenerator.generateDefaultCases();
        List<GuiPairwiseCase> second = PairwiseGenerator.generateDefaultCases();

        assertEquals(first, second);
        assertTrue(first.size() < GuiResolutionCatalog.requestedResolutions().size() * GuiScaleCatalog.minecraftGuiScales().size() * GuiScaleCatalog.witchAssistScales().size());

        Set<Resolution> resolutions = new LinkedHashSet<>(GuiResolutionCatalog.requestedResolutions());
        Set<Integer> mcScales = new LinkedHashSet<>(GuiScaleCatalog.minecraftGuiScales());
        Set<Double> waScales = new LinkedHashSet<>(GuiScaleCatalog.witchAssistScales());
        assertTrue(first.stream().anyMatch(value -> value.resolution().equals(GuiResolutionCatalog.requestedResolutions().get(0))));
        assertTrue(first.stream().anyMatch(value -> value.resolution().equals(GuiResolutionCatalog.requestedResolutions().get(GuiResolutionCatalog.requestedResolutions().size() - 1))));

        Set<String> resolutionMcPairs = new LinkedHashSet<>();
        Set<String> resolutionWaPairs = new LinkedHashSet<>();
        Set<String> mcWaPairs = new LinkedHashSet<>();
        for (GuiPairwiseCase value : first) {
            resolutionMcPairs.add(pair(value.resolution(), value.minecraftGuiScale()));
            resolutionWaPairs.add(pair(value.resolution(), value.witchAssistScale()));
            mcWaPairs.add(pair(value.minecraftGuiScale(), value.witchAssistScale()));
        }

        for (Resolution resolution : resolutions) {
            for (Integer mcScale : mcScales) {
                assertTrue(resolutionMcPairs.contains(pair(resolution, mcScale)));
            }
            for (Double waScale : waScales) {
                assertTrue(resolutionWaPairs.contains(pair(resolution, waScale)));
            }
        }
        for (Integer mcScale : mcScales) {
            for (Double waScale : waScales) {
                assertTrue(mcWaPairs.contains(pair(mcScale, waScale)));
            }
        }
    }

    @Test
    void scaleCatalogsMatchTheAcceptanceMatrix() {
        assertAll(
                () -> assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), GuiScaleCatalog.minecraftGuiScales()),
                () -> assertEquals(List.of(0.65, 0.75, 0.85, 1.0, 1.15, 1.25, 1.5, 1.75, 2.0), GuiScaleCatalog.witchAssistScales()),
                () -> assertFalse(GuiResolutionCatalog.requestedResolutions().contains(new Resolution(960, 540))));
    }

    @Test
    void compactViewportKeepsEveryCategoryHeaderAtADistinctPosition() {
        List<GuiPanelSpec> panels = new java.util.ArrayList<>();
        panels.add(toolbarPanel());
        for (int index = 0; index < 8; index++) {
            panels.add(panel(
                    "panel-category-" + index,
                    List.of(module("module-" + index, "Module " + index, "category", "Description", 1, true)),
                    false));
        }

        GuiLayoutSnapshot snapshot = layoutSnapshot(
                new GuiViewport(1708, 960, 4, 1.0),
                new GuiRuntimeState("", false, "default", Set.of(), Set.of(), Set.of(), "", Optional.empty(), Optional.empty(), Optional.empty()),
                panels,
                SavedGuiLayout.empty());

        GuiPanelFrame toolbar = frame(snapshot, "toolbar");
        Set<GuiRect> categoryBounds = snapshot.panels().stream()
                .filter(panel -> !panel.id().equals("toolbar"))
                .map(GuiPanelFrame::bounds)
                .collect(java.util.stream.Collectors.toSet());
        Map<Double, List<Double>> yPositionsByColumn = new java.util.LinkedHashMap<>();
        for (GuiRect bounds : categoryBounds) {
            yPositionsByColumn.computeIfAbsent(bounds.x(), ignored -> new ArrayList<>()).add(bounds.y());
        }
        double minimumRowStep = GuiLayoutPolicy.standard().headerHeight() + GuiLayoutPolicy.standard().gap();
        boolean rowsAreSeparated = yPositionsByColumn.values().stream().allMatch(values -> {
            values.sort(Double::compareTo);
            for (int index = 1; index < values.size(); index++) {
                if (values.get(index) - values.get(index - 1) < minimumRowStep) {
                    return false;
                }
            }
            return true;
        });

        assertAll(
                () -> assertEquals(8, categoryBounds.size()),
                () -> assertTrue(rowsAreSeparated),
                () -> assertTrue(snapshot.panels().stream()
                        .filter(panel -> !panel.id().equals("toolbar"))
                        .allMatch(GuiPanelFrame::collapsed)),
                () -> assertTrue(snapshot.panels().stream()
                        .filter(panel -> !panel.id().equals("toolbar"))
                        .noneMatch(panel -> panel.bounds().intersects(toolbar.bounds()))));
    }

    @Test
    void panelAndModuleDtosRoundTrip() {
        GuiModuleSpec module = module("module-x", "Module X", "automation", "Module X description", 2, true);
        GuiPanelSpec panel = panel("panel-x", List.of(module), true);
        GuiProfile profile = new GuiProfile("profile-x", "Profile X", SavedGuiLayout.empty());

        assertAll(
                () -> assertEquals("module-x", module.id()),
                () -> assertEquals("panel-x", panel.id()),
                () -> assertEquals("profile-x", profile.id()),
                () -> assertEquals("Profile X", profile.name()));
    }

    private static GuiLayoutSnapshot layoutSnapshot(
            GuiViewport viewport,
            GuiRuntimeState runtimeState,
            List<GuiPanelSpec> panels,
            SavedGuiLayout savedLayout) {
        return GuiLayoutEngine.layout(new GuiLayoutRequest(viewport, panels, savedLayout, runtimeState, GuiLayoutPolicy.standard(), GuiTextWidthMeasurer.monospace(6.0)));
    }

    private static GuiPanelSpec toolbarPanel() {
        return new GuiPanelSpec("toolbar", "WitchAssist", new GuiPoint(12.0, 12.0), new GuiSize(360.0, 126.0), List.of(), true, false, true, true, true);
    }

    private static GuiPanelSpec panel(String id, List<GuiModuleSpec> modules, boolean searchable) {
        return new GuiPanelSpec(id, id, new GuiPoint(28.0, 152.0), new GuiSize(196.0, 286.0), modules, true, true, searchable, false, false);
    }

    private static GuiModuleSpec module(String id, String label, String category, String description, int settingCount, boolean expandable) {
        return new GuiModuleSpec(id, label, category, description, settingCount, expandable);
    }

    private static GuiPanelFrame frame(GuiLayoutSnapshot snapshot, String panelId) {
        return snapshot.panels().stream()
                .filter(panel -> panel.id().equals(panelId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing panel " + panelId));
    }

    private static String pair(Object left, Object right) {
        return left + "::" + right;
    }
}
