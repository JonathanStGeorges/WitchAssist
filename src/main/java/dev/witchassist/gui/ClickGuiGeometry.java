package dev.witchassist.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

record GuiPoint(double x, double y) {
    GuiPoint {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Point coordinates must be finite");
        }
    }

    GuiPoint translate(double dx, double dy) {
        return new GuiPoint(x + dx, y + dy);
    }
}

record GuiSize(double width, double height) {
    GuiSize {
        if (!Double.isFinite(width) || !Double.isFinite(height) || width < 0.0 || height < 0.0) {
            throw new IllegalArgumentException("Size must be finite and non-negative");
        }
    }

    GuiSize clampMin(double minWidth, double minHeight) {
        return new GuiSize(Math.max(width, minWidth), Math.max(height, minHeight));
    }
}

record GuiRect(double x, double y, double width, double height) {
    GuiRect {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(width) || !Double.isFinite(height)) {
            throw new IllegalArgumentException("Rectangle must be finite");
        }
        if (width < 0.0 || height < 0.0) {
            throw new IllegalArgumentException("Rectangle size must be non-negative");
        }
    }

    double left() {
        return x;
    }

    double top() {
        return y;
    }

    double right() {
        return x + width;
    }

    double bottom() {
        return y + height;
    }

    double centerX() {
        return x + width / 2.0;
    }

    double centerY() {
        return y + height / 2.0;
    }

    boolean isEmpty() {
        return width == 0.0 || height == 0.0;
    }

    boolean contains(GuiPoint point) {
        return point.x() >= left() && point.x() <= right() && point.y() >= top() && point.y() <= bottom();
    }

    boolean contains(GuiRect other) {
        return other.left() >= left() && other.top() >= top() && other.right() <= right() && other.bottom() <= bottom();
    }

    boolean intersects(GuiRect other) {
        return other.right() > left() && other.left() < right() && other.bottom() > top() && other.top() < bottom();
    }

    Optional<GuiRect> intersection(GuiRect other) {
        double nx = Math.max(left(), other.left());
        double ny = Math.max(top(), other.top());
        double nr = Math.min(right(), other.right());
        double nb = Math.min(bottom(), other.bottom());
        if (nr <= nx || nb <= ny) {
            return Optional.empty();
        }
        return Optional.of(new GuiRect(nx, ny, nr - nx, nb - ny));
    }

    GuiRect withPosition(double newX, double newY) {
        return new GuiRect(newX, newY, width, height);
    }

    GuiRect withSize(double newWidth, double newHeight) {
        return new GuiRect(x, y, newWidth, newHeight);
    }

    GuiRect translate(double dx, double dy) {
        return new GuiRect(x + dx, y + dy, width, height);
    }

    GuiRect inflate(double horizontal, double vertical) {
        return new GuiRect(x - horizontal, y - vertical, width + horizontal * 2.0, height + vertical * 2.0);
    }

    GuiRect clampWithin(GuiRect bounds) {
        double clampedWidth = Math.min(width, bounds.width());
        double clampedHeight = Math.min(height, bounds.height());
        double clampedX = Math.min(Math.max(x, bounds.left()), bounds.right() - clampedWidth);
        double clampedY = Math.min(Math.max(y, bounds.top()), bounds.bottom() - clampedHeight);
        if (!Double.isFinite(clampedX) || !Double.isFinite(clampedY)) {
            return new GuiRect(bounds.left(), bounds.top(), clampedWidth, clampedHeight);
        }
        return new GuiRect(clampedX, clampedY, clampedWidth, clampedHeight);
    }

    GuiRect fitWithin(GuiSize size) {
        return clampWithin(new GuiRect(0.0, 0.0, size.width(), size.height()));
    }
}

record GuiScissor(int x, int y, int width, int height) {
    GuiScissor {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("Scissor size must be non-negative");
        }
    }

    boolean isValid() {
        return x >= 0 && y >= 0 && width >= 0 && height >= 0;
    }
}

record GuiViewport(int framebufferWidth, int framebufferHeight, int minecraftGuiScale, double witchAssistScale) {
    GuiViewport {
        if (framebufferWidth <= 0 || framebufferHeight <= 0) {
            throw new IllegalArgumentException("Framebuffer size must be positive");
        }
        if (minecraftGuiScale < 0) {
            throw new IllegalArgumentException("Minecraft GUI scale cannot be negative");
        }
        if (!Double.isFinite(witchAssistScale) || witchAssistScale <= 0.0) {
            throw new IllegalArgumentException("WitchAssist scale must be positive");
        }
    }

    int effectiveMinecraftGuiScale() {
        if (minecraftGuiScale > 0) {
            return minecraftGuiScale;
        }
        int autoScale = Math.min(framebufferWidth / 320, framebufferHeight / 240);
        return Math.max(1, autoScale);
    }

    double effectiveScale() {
        return effectiveMinecraftGuiScale() * witchAssistScale;
    }

    double uiWidth() {
        return framebufferWidth / effectiveScale();
    }

    double uiHeight() {
        return framebufferHeight / effectiveScale();
    }

    GuiRect uiBounds() {
        return new GuiRect(0.0, 0.0, uiWidth(), uiHeight());
    }

    double screenToUi(double screenPixels) {
        return screenPixels / effectiveScale();
    }

    double uiToScreen(double uiUnits) {
        return uiUnits * effectiveScale();
    }

    GuiPoint screenToUi(GuiPoint point) {
        return new GuiPoint(screenToUi(point.x()), screenToUi(point.y()));
    }

    GuiPoint uiToScreen(GuiPoint point) {
        return new GuiPoint(uiToScreen(point.x()), uiToScreen(point.y()));
    }

    GuiRect screenToUi(GuiRect rect) {
        return new GuiRect(screenToUi(rect.x()), screenToUi(rect.y()), screenToUi(rect.width()), screenToUi(rect.height()));
    }

    GuiScissor toScissor(GuiRect rect) {
        GuiRect clipped = rect.intersection(uiBounds()).orElse(new GuiRect(uiBounds().left(), uiBounds().top(), 0.0, 0.0));
        double scale = effectiveScale();
        int x = (int) Math.floor(clipped.x() * scale);
        int y = (int) Math.floor(clipped.y() * scale);
        int width = (int) Math.ceil(clipped.width() * scale);
        int height = (int) Math.ceil(clipped.height() * scale);
        return new GuiScissor(Math.max(0, x), Math.max(0, y), Math.max(0, width), Math.max(0, height));
    }
}

interface GuiTextWidthMeasurer {
    double measure(String text);

    static GuiTextWidthMeasurer monospace(double characterWidth) {
        if (!Double.isFinite(characterWidth) || characterWidth <= 0.0) {
            throw new IllegalArgumentException("Character width must be positive");
        }
        return text -> text == null ? 0.0 : text.codePointCount(0, text.length()) * characterWidth;
    }
}

final class GuiTextLayout {
    private GuiTextLayout() {
    }

    static String ellipsize(String text, double maxWidth, GuiTextWidthMeasurer measurer) {
        Objects.requireNonNull(measurer, "measurer");
        if (text == null || text.isEmpty() || maxWidth <= 0.0) {
            return "";
        }
        if (measurer.measure(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        double ellipsisWidth = measurer.measure(ellipsis);
        if (ellipsisWidth > maxWidth) {
            return "";
        }
        int codePoints = text.codePointCount(0, text.length());
        int low = 0;
        int high = codePoints;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            String prefix = prefixByCodePoints(text, mid);
            if (measurer.measure(prefix) <= maxWidth - ellipsisWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return prefixByCodePoints(text, low) + ellipsis;
    }

    private static String prefixByCodePoints(String text, int codePoints) {
        int end = text.offsetByCodePoints(0, codePoints);
        return text.substring(0, end);
    }
}

record GuiModuleSpec(String id, String label, String category, String description, int settingCount, boolean expandable) {
    GuiModuleSpec {
        GuiSupport.validateId("module id", id);
        GuiSupport.validateText("label", label);
        GuiSupport.validateText("category", category);
        GuiSupport.validateText("description", description);
        if (settingCount < 0) {
            throw new IllegalArgumentException("settingCount must be non-negative");
        }
    }
}

record GuiPanelSpec(
        String id,
        String title,
        GuiPoint defaultPosition,
        GuiSize defaultSize,
        List<GuiModuleSpec> modules,
        boolean draggable,
        boolean collapsible,
        boolean searchable,
        boolean favouritesVisible,
        boolean profileStripVisible) {
    GuiPanelSpec {
        GuiSupport.validateId("panel id", id);
        GuiSupport.validateText("title", title);
        Objects.requireNonNull(defaultPosition, "defaultPosition");
        Objects.requireNonNull(defaultSize, "defaultSize");
        modules = List.copyOf(Objects.requireNonNullElse(modules, List.of()));
    }
}

record SavedPanelLayout(
        String panelId,
        double x,
        double y,
        double width,
        double height,
        boolean collapsed,
        double scrollOffset,
        int zOrder,
        List<String> expandedModuleIds) {
    SavedPanelLayout {
        GuiSupport.validateId("panelId", panelId);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(width) || !Double.isFinite(height) || width < 0.0 || height < 0.0) {
            throw new IllegalArgumentException("Panel bounds must be finite and non-negative");
        }
        if (!Double.isFinite(scrollOffset) || scrollOffset < 0.0) {
            throw new IllegalArgumentException("scrollOffset must be finite and non-negative");
        }
        expandedModuleIds = List.copyOf(Objects.requireNonNullElse(expandedModuleIds, List.of()));
    }

    GuiRect rect() {
        return new GuiRect(x, y, width, height);
    }
}

record SavedGuiLayout(
        int version,
        String selectedProfileId,
        String searchQuery,
        boolean favoritesOnly,
        List<String> favoriteModuleIds,
        List<SavedPanelLayout> panels) {
    static final int CURRENT_VERSION = 1;

    SavedGuiLayout {
        if (version <= 0) {
            throw new IllegalArgumentException("version must be positive");
        }
        selectedProfileId = selectedProfileId == null ? "" : selectedProfileId;
        searchQuery = searchQuery == null ? "" : searchQuery;
        favoriteModuleIds = List.copyOf(Objects.requireNonNullElse(favoriteModuleIds, List.of()));
        panels = List.copyOf(Objects.requireNonNullElse(panels, List.of()));
    }

    static SavedGuiLayout empty() {
        return new SavedGuiLayout(CURRENT_VERSION, "", "", false, List.of(), List.of());
    }

    SavedGuiLayout withPanels(List<SavedPanelLayout> newPanels) {
        return new SavedGuiLayout(version, selectedProfileId, searchQuery, favoritesOnly, favoriteModuleIds, newPanels);
    }

    SavedGuiLayout withSearchQuery(String newSearchQuery) {
        return new SavedGuiLayout(version, selectedProfileId, newSearchQuery, favoritesOnly, favoriteModuleIds, panels);
    }

    SavedGuiLayout withSelectedProfileId(String newSelectedProfileId) {
        return new SavedGuiLayout(version, newSelectedProfileId, searchQuery, favoritesOnly, favoriteModuleIds, panels);
    }

    SavedGuiLayout sanitise() {
        LinkedHashSet<String> favourites = new LinkedHashSet<>(favoriteModuleIds);
        LinkedHashMap<String, SavedPanelLayout> uniquePanels = new LinkedHashMap<>();
        for (SavedPanelLayout panel : panels) {
            uniquePanels.putIfAbsent(panel.panelId(), panel);
        }
        return new SavedGuiLayout(version, selectedProfileId, searchQuery, favoritesOnly, List.copyOf(favourites), List.copyOf(uniquePanels.values()));
    }
}

record GuiProfile(String id, String name, SavedGuiLayout layout) {
    GuiProfile {
        GuiSupport.validateId("profile id", id);
        GuiSupport.validateText("profile name", name);
        layout = Objects.requireNonNull(layout, "layout");
    }
}

record GuiRuntimeState(
        String searchQuery,
        boolean favoritesOnly,
        String selectedProfileId,
        Set<String> favouriteModuleIds,
        Set<String> expandedPanelIds,
        Set<String> expandedModuleIds,
        String focusedPanelId,
        Optional<GuiPoint> tooltipAnchor,
        Optional<GuiSize> tooltipSize,
        Optional<GuiSize> modalSize) {
    GuiRuntimeState {
        searchQuery = searchQuery == null ? "" : searchQuery;
        selectedProfileId = selectedProfileId == null ? "" : selectedProfileId;
        focusedPanelId = focusedPanelId == null ? "" : focusedPanelId;
        favouriteModuleIds = GuiSupport.orderedSet(favouriteModuleIds);
        expandedPanelIds = GuiSupport.orderedSet(expandedPanelIds);
        expandedModuleIds = GuiSupport.orderedSet(expandedModuleIds);
        tooltipAnchor = Objects.requireNonNullElse(tooltipAnchor, Optional.empty());
        tooltipSize = Objects.requireNonNullElse(tooltipSize, Optional.empty());
        modalSize = Objects.requireNonNullElse(modalSize, Optional.empty());
    }
}

record GuiLayoutPolicy(
        double margin,
        double gap,
        double headerHeight,
        double searchBarHeight,
        double rowHeight,
        double expandedSettingHeight,
        double footerHeight,
        double minPanelWidth,
        double minPanelHeight,
        double controlSize,
        double controlInset,
        double scrollBarWidth,
        double tooltipPadding,
        double modalPadding) {
    GuiLayoutPolicy {
        GuiSupport.validatePositive("margin", margin);
        GuiSupport.validatePositive("gap", gap);
        GuiSupport.validatePositive("headerHeight", headerHeight);
        GuiSupport.validatePositive("searchBarHeight", searchBarHeight);
        GuiSupport.validatePositive("rowHeight", rowHeight);
        GuiSupport.validatePositive("expandedSettingHeight", expandedSettingHeight);
        GuiSupport.validatePositive("footerHeight", footerHeight);
        GuiSupport.validatePositive("minPanelWidth", minPanelWidth);
        GuiSupport.validatePositive("minPanelHeight", minPanelHeight);
        GuiSupport.validatePositive("controlSize", controlSize);
        GuiSupport.validatePositive("controlInset", controlInset);
        GuiSupport.validatePositive("scrollBarWidth", scrollBarWidth);
        GuiSupport.validatePositive("tooltipPadding", tooltipPadding);
        GuiSupport.validatePositive("modalPadding", modalPadding);
    }

    static GuiLayoutPolicy standard() {
        return new GuiLayoutPolicy(8.0, 2.0, 16.0, 16.0, 14.0, 12.0, 8.0, 112.0, 78.0, 12.0, 4.0, 6.0, 6.0, 16.0);
    }
}

record GuiLayoutRequest(
        GuiViewport viewport,
        List<GuiPanelSpec> panels,
        SavedGuiLayout savedLayout,
        GuiRuntimeState runtimeState,
        GuiLayoutPolicy policy,
        GuiTextWidthMeasurer textWidthMeasurer) {
    GuiLayoutRequest {
        viewport = Objects.requireNonNull(viewport, "viewport");
        panels = List.copyOf(Objects.requireNonNullElse(panels, List.of()));
        savedLayout = Objects.requireNonNullElse(savedLayout, SavedGuiLayout.empty()).sanitise();
        runtimeState = Objects.requireNonNullElse(
                runtimeState,
                new GuiRuntimeState("", false, "", Set.of(), Set.of(), Set.of(), "", Optional.empty(), Optional.empty(), Optional.empty()));
        policy = Objects.requireNonNullElse(policy, GuiLayoutPolicy.standard());
        textWidthMeasurer = Objects.requireNonNullElse(textWidthMeasurer, GuiTextWidthMeasurer.monospace(6.0));
    }
}

record GuiModuleFrame(
        String id,
        GuiRect rowBounds,
        GuiRect settingsBounds,
        GuiRect hitbox,
        String truncatedLabel,
        boolean visible,
        boolean expanded,
        boolean favourite,
        int rowIndex,
        int settingCount) {
}

record GuiPanelFrame(
        String id,
        GuiRect bounds,
        GuiRect contentBounds,
        GuiRect headerHitbox,
        GuiRect collapseHitbox,
        GuiRect searchHitbox,
        GuiScissor scissor,
        String truncatedTitle,
        boolean collapsed,
        boolean searchable,
        boolean favouritesVisible,
        boolean profileStripVisible,
        double scrollExtent,
        double scrollOffset,
        int zIndex,
        List<GuiModuleFrame> moduleFrames) {
    GuiPanelFrame {
        moduleFrames = List.copyOf(Objects.requireNonNullElse(moduleFrames, List.of()));
    }
}

record GuiLayoutSnapshot(
        GuiViewport viewport,
        SavedGuiLayout effectiveLayout,
        GuiRuntimeState runtimeState,
        List<GuiPanelFrame> panels,
        List<String> zOrder,
        Optional<GuiRect> tooltipBounds,
        Optional<GuiRect> modalBounds) {
    GuiLayoutSnapshot {
        panels = List.copyOf(Objects.requireNonNullElse(panels, List.of()));
        zOrder = List.copyOf(Objects.requireNonNullElse(zOrder, List.of()));
        tooltipBounds = Objects.requireNonNullElse(tooltipBounds, Optional.empty());
        modalBounds = Objects.requireNonNullElse(modalBounds, Optional.empty());
    }
}

final class GuiLayoutEngine {
    private GuiLayoutEngine() {
    }

    static GuiLayoutSnapshot layout(GuiLayoutRequest request) {
        GuiViewport viewport = request.viewport();
        GuiLayoutPolicy policy = request.policy();
        GuiRect uiBounds = viewport.uiBounds();
        List<GuiPanelSpec> specs = request.panels();
        Map<String, SavedPanelLayout> savedPanelMap = new LinkedHashMap<>();
        for (SavedPanelLayout panel : request.savedLayout().panels()) {
            savedPanelMap.putIfAbsent(panel.panelId(), panel);
        }

        List<PanelPlacement> placements = new ArrayList<>();
        GuiFlowCursor cursor = new GuiFlowCursor(policy.margin(), policy.margin(), uiBounds.right() - policy.margin(), uiBounds.bottom() - policy.margin(), policy.gap());
        for (int i = 0; i < specs.size(); i++) {
            GuiPanelSpec spec = specs.get(i);
            SavedPanelLayout saved = savedPanelMap.get(spec.id());
            GuiRect recovered = recoverPanelRect(spec, saved, uiBounds, policy, cursor, i);
            double scrollOffset = saved == null ? 0.0 : saved.scrollOffset();
            placements.add(new PanelPlacement(spec, saved, recovered, scrollOffset));
            cursor.place(recovered);
        }

        List<String> zOrder = raiseFocusedPanel(placements, request.runtimeState().focusedPanelId());
        Map<String, Integer> zIndexByPanel = new LinkedHashMap<>();
        for (int i = 0; i < zOrder.size(); i++) {
            zIndexByPanel.put(zOrder.get(i), i);
        }

        List<GuiPanelFrame> frames = new ArrayList<>();
        for (PanelPlacement placement : placements) {
            int zIndex = zIndexByPanel.getOrDefault(placement.spec().id(), 0);
            frames.add(buildPanelFrame(viewport, policy, request.textWidthMeasurer(), request.runtimeState(), placement, zIndex));
        }
        frames.sort((a, b) -> Integer.compare(a.zIndex(), b.zIndex()));

        Optional<GuiRect> tooltip = request.runtimeState().tooltipAnchor().flatMap(anchor ->
                request.runtimeState().tooltipSize().map(size -> placeTooltip(viewport, anchor, size, policy)));
        Optional<GuiRect> modal = request.runtimeState().modalSize().map(size -> placeModal(viewport, size, policy));

        SavedGuiLayout effectiveLayout = new SavedGuiLayout(
                request.savedLayout().version(),
                request.runtimeState().selectedProfileId().isEmpty() ? request.savedLayout().selectedProfileId() : request.runtimeState().selectedProfileId(),
                request.runtimeState().searchQuery().isEmpty() ? request.savedLayout().searchQuery() : request.runtimeState().searchQuery(),
                request.runtimeState().favoritesOnly(),
                List.copyOf(request.runtimeState().favouriteModuleIds()),
                placements.stream().map(PanelPlacement::toSavedLayout).toList());

        return new GuiLayoutSnapshot(viewport, effectiveLayout, request.runtimeState(), frames, zOrder, tooltip, modal);
    }

    static GuiRect placeTooltip(GuiViewport viewport, GuiPoint anchor, GuiSize size, GuiLayoutPolicy policy) {
        GuiRect bounds = viewport.uiBounds();
        double width = Math.min(size.width(), Math.max(policy.minPanelWidth(), bounds.width() * 0.55));
        double height = Math.min(size.height(), Math.max(policy.headerHeight() + policy.rowHeight(), bounds.height() * 0.35));
        double x = anchor.x() + policy.tooltipPadding();
        double y = anchor.y() + policy.tooltipPadding();
        if (x + width > bounds.right()) {
            x = anchor.x() - width - policy.tooltipPadding();
        }
        if (y + height > bounds.bottom()) {
            y = anchor.y() - height - policy.tooltipPadding();
        }
        return new GuiRect(x, y, width, height).clampWithin(bounds.inflate(-policy.tooltipPadding(), -policy.tooltipPadding()));
    }

    static GuiRect placeModal(GuiViewport viewport, GuiSize size, GuiLayoutPolicy policy) {
        GuiRect bounds = viewport.uiBounds();
        double maxWidth = bounds.width() - policy.modalPadding() * 2.0;
        double maxHeight = bounds.height() - policy.modalPadding() * 2.0;
        double width = Math.min(size.width(), Math.max(policy.minPanelWidth(), maxWidth));
        double height = Math.min(size.height(), Math.max(policy.minPanelHeight(), maxHeight));
        double x = bounds.left() + (bounds.width() - width) / 2.0;
        double y = bounds.top() + (bounds.height() - height) / 2.0;
        return new GuiRect(x, y, width, height).clampWithin(bounds.inflate(-policy.modalPadding(), -policy.modalPadding()));
    }

    private static GuiPanelFrame buildPanelFrame(
            GuiViewport viewport,
            GuiLayoutPolicy policy,
            GuiTextWidthMeasurer measurer,
            GuiRuntimeState runtimeState,
            PanelPlacement placement,
            int zIndex) {

        GuiPanelSpec spec = placement.spec();
        GuiRect bounds = placement.rect();
        boolean collapsed = (placement.saved() != null && placement.saved().collapsed()
                || placement.saved() == null && bounds.height() <= policy.headerHeight())
                && !runtimeState.expandedPanelIds().contains(spec.id());
        double titleWidth = bounds.width() - policy.controlInset() * 3.0 - policy.controlSize();
        String truncatedTitle = GuiTextLayout.ellipsize(spec.title(), Math.max(0.0, titleWidth), measurer);

        GuiRect headerHitbox = new GuiRect(bounds.left(), bounds.top(), bounds.width(), policy.headerHeight());
        GuiRect collapseHitbox = new GuiRect(
                bounds.right() - policy.controlInset() - policy.controlSize(),
                bounds.top() + (policy.headerHeight() - policy.controlSize()) / 2.0,
                policy.controlSize(),
                policy.controlSize());
        GuiRect searchHitbox = spec.searchable()
                ? new GuiRect(bounds.left() + policy.controlInset(), bounds.top() + policy.headerHeight() + policy.gap(), bounds.width() - policy.controlInset() * 2.0, policy.searchBarHeight())
                : new GuiRect(bounds.left(), bounds.top(), 0.0, 0.0);

        List<GuiModuleFrame> moduleFrames = new ArrayList<>();
        double contentY = bounds.top() + policy.headerHeight();
        if (spec.searchable()) {
            contentY += policy.searchBarHeight() + policy.gap();
        }
        if (spec.profileStripVisible()) {
            contentY += policy.rowHeight() + policy.gap();
        }

        List<GuiModuleSpec> visibleModules = filterModules(spec.modules(), runtimeState);
        double contentHeight = measureModuleContentHeight(visibleModules, runtimeState, placement, policy);
        double visibleContentHeight = Math.max(0.0, bounds.height() - (contentY - bounds.top()) - policy.footerHeight());
        double scrollExtent = Math.max(0.0, contentHeight - visibleContentHeight);
        double scrollOffset = clamp(placement.scrollOffset(), 0.0, scrollExtent);
        double moduleY = contentY - scrollOffset;
        for (int i = 0; i < visibleModules.size(); i++) {
            GuiModuleSpec module = visibleModules.get(i);
            boolean expanded = runtimeState.expandedModuleIds().contains(module.id()) || placement.saved() != null && placement.saved().expandedModuleIds().contains(module.id());
            GuiRect rowBounds = new GuiRect(bounds.left() + policy.controlInset(), moduleY, bounds.width() - policy.controlInset() * 2.0 - policy.scrollBarWidth(), policy.rowHeight());
            GuiRect settingsBounds = expanded
                    ? new GuiRect(rowBounds.left(), rowBounds.bottom(), rowBounds.width(), module.settingCount() * policy.expandedSettingHeight())
                    : new GuiRect(rowBounds.left(), rowBounds.bottom(), rowBounds.width(), 0.0);
            GuiRect hitbox = rowBounds;
            moduleFrames.add(new GuiModuleFrame(
                    module.id(),
                    rowBounds,
                    settingsBounds,
                    hitbox,
                    GuiTextLayout.ellipsize(module.label(), rowBounds.width() - policy.controlInset() * 2.0, measurer),
                    true,
                    expanded,
                    runtimeState.favouriteModuleIds().contains(module.id()),
                    i,
                    module.settingCount()));
            moduleY += policy.rowHeight() + (expanded ? settingsBounds.height() : 0.0) + policy.gap();
        }
        GuiRect contentBounds = new GuiRect(bounds.left(), contentY, bounds.width(), Math.max(0.0, bounds.bottom() - contentY - policy.footerHeight()));
        GuiScissor scissor = viewport.toScissor(contentBounds);

        return new GuiPanelFrame(
                spec.id(),
                bounds,
                contentBounds,
                headerHitbox,
                collapseHitbox,
                searchHitbox,
                scissor,
                truncatedTitle,
                collapsed,
                spec.searchable(),
                spec.favouritesVisible(),
                spec.profileStripVisible(),
                scrollExtent,
                scrollOffset,
                zIndex,
                moduleFrames);
    }

    private static GuiRect recoverPanelRect(GuiPanelSpec spec, SavedPanelLayout saved, GuiRect uiBounds, GuiLayoutPolicy policy, GuiFlowCursor cursor, int index) {
        GuiRect candidate = saved == null
                ? new GuiRect(spec.defaultPosition().x(), spec.defaultPosition().y(), spec.defaultSize().width(), spec.defaultSize().height())
                : saved.rect();
        double width = clamp(candidate.width(), policy.minPanelWidth(), uiBounds.width() - policy.margin() * 2.0);
        boolean compactCategory = saved == null
                && !"toolbar".equals(spec.id())
                && uiBounds.height() < 360.0;
        double height = compactCategory
                ? policy.headerHeight()
                : clamp(candidate.height(), policy.minPanelHeight(), uiBounds.height() - policy.margin() * 2.0);
        boolean invalid = saved == null || !candidate.intersects(uiBounds) || !candidateFits(uiBounds, candidate);
        GuiRect placed = invalid
                ? cursor.next(spec.defaultPosition(), new GuiSize(width, height), index)
                : new GuiRect(clamp(candidate.x(), policy.margin(), uiBounds.right() - policy.margin() - width), clamp(candidate.y(), policy.margin(), uiBounds.bottom() - policy.margin() - height), width, height);
        if (!uiBounds.contains(placed)) {
            placed = placed.clampWithin(uiBounds.inflate(-policy.margin(), -policy.margin()));
        }
        return placed;
    }

    private static boolean candidateFits(GuiRect uiBounds, GuiRect rect) {
        return rect.width() > 0.0 && rect.height() > 0.0 && rect.left() >= uiBounds.left() && rect.top() >= uiBounds.top() && rect.right() <= uiBounds.right() && rect.bottom() <= uiBounds.bottom();
    }

    private static double measureModuleContentHeight(List<GuiModuleSpec> visibleModules, GuiRuntimeState runtimeState, PanelPlacement placement, GuiLayoutPolicy policy) {
        double height = 0.0;
        for (GuiModuleSpec module : visibleModules) {
            boolean expanded = runtimeState.expandedModuleIds().contains(module.id()) || placement.saved() != null && placement.saved().expandedModuleIds().contains(module.id());
            height += policy.rowHeight();
            if (expanded) {
                height += module.settingCount() * policy.expandedSettingHeight();
            }
            height += policy.gap();
        }
        return height;
    }

    private static List<GuiModuleSpec> filterModules(List<GuiModuleSpec> modules, GuiRuntimeState state) {
        if (modules.isEmpty()) {
            return List.of();
        }
        String query = state.searchQuery().trim().toLowerCase();
        List<GuiModuleSpec> visible = new ArrayList<>();
        for (GuiModuleSpec module : modules) {
            if (state.favoritesOnly() && !state.favouriteModuleIds().contains(module.id())) {
                continue;
            }
            if (!query.isEmpty()) {
                String haystack = (module.label() + " " + module.category() + " " + module.description()).toLowerCase();
                if (!haystack.contains(query)) {
                    continue;
                }
            }
            visible.add(module);
        }
        return visible;
    }

    private static List<String> raiseFocusedPanel(List<PanelPlacement> placements, String focusedPanelId) {
        LinkedHashSet<String> order = new LinkedHashSet<>();
        for (PanelPlacement placement : placements) {
            order.add(placement.spec().id());
        }
        if (focusedPanelId != null && !focusedPanelId.isBlank() && order.remove(focusedPanelId)) {
            order.add(focusedPanelId);
        }
        return List.copyOf(order);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class GuiFlowCursor {
        private final double left;
        private final double top;
        private final double right;
        private final double bottom;
        private final double gap;
        private double cursorX;
        private double cursorY;
        private double rowHeight;

        private GuiFlowCursor(double left, double top, double right, double bottom, double gap) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.gap = gap;
            this.cursorX = left;
            this.cursorY = top;
            this.rowHeight = 0.0;
        }

        private GuiRect next(GuiPoint defaultPosition, GuiSize size, int index) {
            if (cursorX + size.width() > right && cursorX > left) {
                cursorX = left;
                cursorY += rowHeight + gap;
                rowHeight = 0.0;
            }
            if (cursorY + size.height() > bottom && cursorY > top) {
                cursorX = left + ((index % 2 == 0) ? 0.0 : size.width() + gap);
                cursorY = top;
                rowHeight = 0.0;
            }
            if (index == 0) {
                return new GuiRect(left, top, Math.max(0.0, right - left), size.height());
            }
            GuiRect rect = new GuiRect(Math.max(left, cursorX), Math.max(top, cursorY), size.width(), size.height());
            cursorX += size.width() + gap;
            rowHeight = Math.max(rowHeight, size.height());
            return rect;
        }

        private void place(GuiRect rect) {
            cursorX = rect.x() + rect.width() + gap;
            rowHeight = Math.max(rowHeight, rect.height());
            if (rect.bottom() > cursorY + rowHeight) {
                rowHeight = rect.height();
            }
        }
    }

    private record PanelPlacement(GuiPanelSpec spec, SavedPanelLayout saved, GuiRect rect, double scrollOffset) {
        private SavedPanelLayout toSavedLayout() {
            return new SavedPanelLayout(
                    spec.id(),
                    rect.x(),
                    rect.y(),
                    rect.width(),
                    rect.height(),
                    saved != null ? saved.collapsed() : rect.height() <= 18.0,
                    scrollOffset,
                    saved != null ? saved.zOrder() : 0,
                    saved != null ? saved.expandedModuleIds() : List.of());
        }
    }
}

final class GuiSupport {
    private GuiSupport() {
    }

    static void validateText(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }

    static void validateId(String name, String value) {
        validateText(name, value);
    }

    static void validatePositive(String name, double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    static Set<String> orderedSet(Set<String> values) {
        LinkedHashSet<String> ordered = new LinkedHashSet<>();
        if (values != null) {
            ordered.addAll(values);
        }
        return Collections.unmodifiableSet(ordered);
    }
}

record Resolution(int width, int height) {
    Resolution {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Resolution must be positive");
        }
    }
}

final class GuiResolutionCatalog {
    private GuiResolutionCatalog() {
    }

    static List<Resolution> requestedResolutions() {
        return List.of(
                new Resolution(640, 360),
                new Resolution(854, 480),
                new Resolution(960, 540),
                new Resolution(1024, 576),
                new Resolution(1280, 720),
                new Resolution(1366, 768),
                new Resolution(1600, 900),
                new Resolution(1920, 1080),
                new Resolution(2560, 1440),
                new Resolution(3440, 1440),
                new Resolution(3840, 2160));
    }
}

final class GuiScaleCatalog {
    private GuiScaleCatalog() {
    }

    static List<Integer> minecraftGuiScales() {
        return List.of(1, 2, 3, 4, 5, 6, 7);
    }

    static List<Double> witchAssistScales() {
        return List.of(0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 2.25, 2.5, 3.0);
    }
}
