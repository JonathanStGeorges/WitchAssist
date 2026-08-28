package dev.witchassist.gui;

import dev.witchassist.core.ModuleCategory;
import dev.witchassist.core.ModuleDescriptor;
import dev.witchassist.core.ModulePlatform;
import dev.witchassist.core.ModuleRegistry;
import dev.witchassist.core.ModuleRuntime;
import dev.witchassist.core.ModuleSetting;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class WitchAssistClickGuiScreen extends Screen {
    private static final GuiLayoutPolicy POLICY = GuiLayoutPolicy.standard();
    private static final GuiTextWidthMeasurer DEFAULT_TEXT = GuiTextWidthMeasurer.monospace(6.0);

    private final GuiModuleSource moduleSource;
    private final List<GuiPanelSpec> panelSpecs;
    private final Map<String, ProfileState> profiles = new LinkedHashMap<>();
    private final Map<String, Integer> moduleBinds = new LinkedHashMap<>();
    private final List<NotificationEntry> notifications = new ArrayList<>();
    private final LinkedHashSet<String> favourites = new LinkedHashSet<>();
    private final LinkedHashSet<String> expandedPanelIds = new LinkedHashSet<>();
    private final LinkedHashSet<String> expandedModuleIds = new LinkedHashSet<>();

    private SavedGuiLayout savedLayout = SavedGuiLayout.empty();
    private GuiLayoutSnapshot lastSnapshot;
    private String activeProfileId = "default";
    private String searchQuery = "";
    private boolean favoritesOnly;
    private double uiScale = 1.0;
    private double opacity = 0.92;
    private double animation = 0.70;
    private String focusedPanelId = "";
    private String draggingPanelId = "";
    private GuiPoint dragOffset = new GuiPoint(0.0, 0.0);
    private String bindCaptureModuleId = "";
    private boolean searchFocused;
    private boolean modalOpen;
    private double scrollAccumulator;

    public WitchAssistClickGuiScreen(ModulePlatform modulePlatform) {
        this(new ModulePlatformSource(modulePlatform));
    }

    public WitchAssistClickGuiScreen(ModuleRegistry registry) {
        this(new ModulePlatformSource(new ModulePlatform(registry)));
    }

    WitchAssistClickGuiScreen(GuiModuleSource moduleSource) {
        super(Text.literal("WitchAssist"));
        this.moduleSource = Objects.requireNonNull(moduleSource, "moduleSource");
        this.panelSpecs = buildPanelSpecs(moduleSource.runtimes());
        profiles.put("default", new ProfileState("default", "Default", SavedGuiLayout.empty(), 1.0, 0.92, 0.70));
        profiles.put("compact", new ProfileState("compact", "Compact", SavedGuiLayout.empty(), 0.88, 0.86, 0.55));
        profiles.put("atlas", new ProfileState("atlas", "Atlas", SavedGuiLayout.empty(), 1.12, 0.96, 0.85));
        applyProfile("default");
    }

    public SavedGuiLayout savedLayout() {
        return savedLayout;
    }

    public GuiLayoutSnapshot lastSnapshot() {
        return lastSnapshot;
    }

    public void resetLayout() {
        savedLayout = SavedGuiLayout.empty();
        focusedPanelId = "";
        draggingPanelId = "";
        dragOffset = new GuiPoint(0.0, 0.0);
        expandedPanelIds.clear();
        expandedModuleIds.clear();
        searchFocused = false;
        bindCaptureModuleId = "";
        notifications.add(NotificationEntry.info("Layout reset"));
        applyProfile(activeProfileId);
    }

    public void setSearchQuery(String query) {
        searchQuery = query == null ? "" : query;
        saveCurrentState();
    }

    public void toggleFavourite(String moduleId) {
        if (moduleId == null || moduleId.isBlank()) {
            return;
        }
        if (!favourites.add(moduleId)) {
            favourites.remove(moduleId);
        }
        notifications.add(NotificationEntry.info("Favourite updated: " + moduleId));
        saveCurrentState();
    }

    public void selectProfile(String profileId) {
        if (profileId == null || profileId.isBlank() || !profiles.containsKey(profileId)) {
            return;
        }
        saveProfile(activeProfileId);
        applyProfile(profileId);
        notifications.add(NotificationEntry.info("Profile selected: " + profileId));
    }

    @Override
    protected void init() {
        recalculateLayout();
    }

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        super.resize(client, width, height);
        recalculateLayout();
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !modalOpen;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        GuiViewport viewport = viewport();
        GuiLayoutSnapshot snapshot = recalculateLayout(viewport);
        lastSnapshot = snapshot;

        context.fill(0, 0, this.width, this.height, tinted(0x10131B, opacity * 0.94));
        context.fill(0, 0, this.width, 2, 0xE0D39E53);

        for (GuiPanelFrame panel : snapshot.panels()) {
            renderPanel(context, panel, mouseX, mouseY);
        }

        renderNotifications(context, delta);
        if (modalOpen) {
            renderModal(context, viewport, mouseX, mouseY);
        } else {
            renderHoverTooltip(context, viewport, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        GuiLayoutSnapshot snapshot = ensureSnapshot();
        GuiPoint uiMouse = toUi(mouseX, mouseY);
        HitResult hit = hitTest(snapshot, uiMouse);
        if (modalOpen && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (hit.kind != HitKind.MODAL) {
                modalOpen = false;
                bindCaptureModuleId = "";
                notifications.add(NotificationEntry.info("Modal closed"));
                return true;
            }
        }

        if (hit.kind == HitKind.TOOLBAR_SEARCH && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            searchFocused = true;
            return true;
        }

        if (hit.kind == HitKind.PROFILE_CHIP && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            selectProfile(hit.targetId);
            return true;
        }

        if (hit.kind == HitKind.TOOLBAR_FAVOURITES && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            favoritesOnly = !favoritesOnly;
            notifications.add(NotificationEntry.info(favoritesOnly ? "Favourites only" : "All modules"));
            return true;
        }

        if (hit.kind == HitKind.TOOLBAR_SETTING && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            cycleToolbarSetting(hit.settingId, 1);
            return true;
        }

        if (hit.kind == HitKind.PANEL_HEADER) {
            focusedPanelId = hit.targetId;
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                draggingPanelId = hit.targetId;
                dragOffset = new GuiPoint(uiMouse.x() - hit.bounds.x(), uiMouse.y() - hit.bounds.y());
                notifications.add(NotificationEntry.info("Dragging " + hit.targetId));
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                togglePanelCollapse(hit.targetId);
                return true;
            }
        }

        if (hit.kind == HitKind.PANEL_MODULE) {
            focusedPanelId = hit.panelId;
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                toggleModule(hit.targetId);
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                toggleModuleExpansion(hit.targetId);
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                startBindCapture(hit.targetId);
                return true;
            }
        }

        if (hit.kind == HitKind.MODAL && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return true;
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && hit.kind != HitKind.NONE) {
            focusedPanelId = hit.panelId;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && !draggingPanelId.isBlank()) {
            draggingPanelId = "";
            recalculateLayout();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && !draggingPanelId.isBlank()) {
            moveDraggedPanel(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (modalOpen) {
            return true;
        }
        GuiPoint uiMouse = toUi(mouseX, mouseY);
        HitResult hit = hitTest(ensureSnapshot(), uiMouse);
        if (hit.kind == HitKind.PANEL_MODULE || hit.kind == HitKind.PANEL_BODY) {
            scrollAccumulator += verticalAmount;
            adjustPanelScroll(hit.panelId, verticalAmount * 14.0);
            return true;
        }
        if (hit.kind == HitKind.TOOLBAR_SETTING) {
            cycleToolbarSetting(hit.settingId, verticalAmount > 0.0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindCaptureModuleId.isBlank()) {
            if (searchFocused) {
                if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                    searchFocused = false;
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                    return true;
                }
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE && modalOpen) {
                modalOpen = false;
                notifications.add(NotificationEntry.info("Modal closed"));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_R && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
                resetLayout();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_LEFT_BRACKET) {
                uiScale = clamp(uiScale - 0.05, 0.65, 1.60);
                notifications.add(NotificationEntry.info("UI scale " + formatPercent(uiScale)));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT_BRACKET) {
                uiScale = clamp(uiScale + 0.05, 0.65, 1.60);
                notifications.add(NotificationEntry.info("UI scale " + formatPercent(uiScale)));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_MINUS) {
                opacity = clamp(opacity - 0.05, 0.35, 1.0);
                notifications.add(NotificationEntry.info("Opacity " + formatPercent(opacity)));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_EQUAL) {
                opacity = clamp(opacity + 0.05, 0.35, 1.0);
                notifications.add(NotificationEntry.info("Opacity " + formatPercent(opacity)));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_SEMICOLON) {
                animation = clamp(animation - 0.05, 0.20, 1.0);
                notifications.add(NotificationEntry.info("Animation " + formatPercent(animation)));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_APOSTROPHE) {
                animation = clamp(animation + 0.05, 0.20, 1.0);
                notifications.add(NotificationEntry.info("Animation " + formatPercent(animation)));
                return true;
            }
        }
        if (!bindCaptureModuleId.isBlank()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                notifications.add(NotificationEntry.info("Bind capture cancelled"));
                bindCaptureModuleId = "";
                modalOpen = false;
                return true;
            }
            moduleBinds.put(bindCaptureModuleId, keyCode);
            notifications.add(NotificationEntry.info("Bound " + bindCaptureModuleId + " -> " + keyCode));
            bindCaptureModuleId = "";
            modalOpen = false;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && !Character.isISOControl(chr)) {
            searchQuery = searchQuery + chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private void renderPanel(DrawContext context, GuiPanelFrame frame, int mouseX, int mouseY) {
        GuiRect bounds = toScreen(frame.bounds());
        GuiRect header = toScreen(frame.headerHitbox());
        GuiRect content = toScreen(frame.contentBounds());
        boolean toolbar = "toolbar".equals(frame.id());
        int base = toolbar ? 0xD01B2029 : 0xD0181D24;
        int accent = categoryAccent(frame.id());
        if (frame.collapsed()) {
            context.fill((int) bounds.x(), (int) bounds.y(), (int) bounds.right(), (int) (bounds.y() + header.height()), base);
        } else {
            context.fill((int) bounds.x(), (int) bounds.y(), (int) bounds.right(), (int) bounds.bottom(), base);
        }
        context.fill((int) header.x(), (int) header.y(), (int) header.right(), (int) header.bottom(), accent);
        context.drawBorder((int) bounds.x(), (int) bounds.y(), (int) bounds.width(), (int) bounds.height(), 0x66F4E7C9);
        context.drawTextWithShadow(textRenderer, Text.literal(frame.truncatedTitle()), (int) header.x() + 8, (int) header.y() + 5, 0xFFF8F4E8);
        drawControlGlyph(context, frame, toolbar);

        if (frame.collapsed()) {
            return;
        }

        if (toolbar) {
            renderToolbarContent(context, frame);
            return;
        }

        context.enableScissor((int) content.x(), (int) content.y(), (int) content.right(), (int) content.bottom());
        for (GuiModuleFrame module : frame.moduleFrames()) {
            renderModule(context, module, frame, mouseX, mouseY);
        }
        context.disableScissor();
    }

    private void renderToolbarContent(DrawContext context, GuiPanelFrame frame) {
        GuiRect content = toScreen(frame.contentBounds());
        GuiRect search = toScreen(frame.searchHitbox());
        context.fill((int) content.x(), (int) content.y(), (int) content.right(), (int) content.bottom(), 0xAA111722);

        context.fill((int) search.x(), (int) search.y(), (int) search.right(), (int) search.bottom(), searchFocused ? 0xFF314358 : 0xFF20283A);
        context.drawBorder((int) search.x(), (int) search.y(), (int) search.width(), (int) search.height(), 0x88E0B164);
        String query = searchQuery.isEmpty() ? "Search modules, profiles, favourites..." : searchQuery;
        context.drawTextWithShadow(textRenderer, Text.literal(query), (int) search.x() + 6, (int) search.y() + 4, searchQuery.isEmpty() ? 0x88EDE1CF : 0xFFF5F2E7);

        double chipY = search.bottom() + 7.0 * uiScale;
        double chipX = content.x() + 8.0 * uiScale;
        drawChip(context, chipX, chipY, 70.0 * uiScale, 16.0 * uiScale, favoritesOnly ? "Favourites" : "All", favoritesOnly ? 0xFF9E6B2C : 0xFF2D3544);
        drawChip(context, chipX + 78.0 * uiScale, chipY, 90.0 * uiScale, 16.0 * uiScale, "UI " + formatPercent(uiScale), 0xFF2D3544);
        drawChip(context, chipX + 176.0 * uiScale, chipY, 96.0 * uiScale, 16.0 * uiScale, "Opacity " + formatPercent(opacity), 0xFF2D3544);
        drawChip(context, chipX + 280.0 * uiScale, chipY, 108.0 * uiScale, 16.0 * uiScale, "Motion " + formatPercent(animation), 0xFF2D3544);

        double profileX = content.x() + 8.0 * uiScale;
        double profileY = chipY + 22.0 * uiScale;
        for (ProfileState profile : profiles.values()) {
            boolean selected = profile.id.equals(activeProfileId);
            double chipWidth = Math.max(52.0 * uiScale, textRenderer.getWidth(profile.name) + 16.0 * uiScale);
            drawChip(context, profileX, profileY, chipWidth, 16.0 * uiScale, profile.name, selected ? 0xFF7A5A2E : 0xFF283041);
            profileX += chipWidth + 6.0 * uiScale;
        }
    }

    private void renderModule(DrawContext context, GuiModuleFrame module, GuiPanelFrame panel, int mouseX, int mouseY) {
        GuiRect row = toScreen(module.rowBounds());
        GuiRect settings = toScreen(module.settingsBounds());
        boolean hovered = row.contains(new GuiPoint(mouseX, mouseY));
        int background = module.expanded() ? 0xE0202A33 : 0xD01A2029;
        if (hovered) {
            background = module.expanded() ? 0xF02A3847 : 0xE0282F3A;
        }
        if (module.favourite()) {
            background = tint(background, 0.18);
        }
        context.fill((int) row.x(), (int) row.y(), (int) row.right(), (int) row.bottom(), background);
        context.drawBorder((int) row.x(), (int) row.y(), (int) row.width(), (int) row.height(), hovered ? 0x99D7B56C : 0x55161B22);
        context.drawTextWithShadow(textRenderer, Text.literal(module.truncatedLabel()), (int) row.x() + 5, (int) row.y() + 3, module.visible() ? 0xFFF3EAD3 : 0xFF9CA5B5);
        String right = module.expanded() ? "open" : "toggle";
        if (module.favourite()) {
            right = "fav";
        }
        context.drawTextWithShadow(textRenderer, Text.literal(right), (int) row.right() - textRenderer.getWidth(right) - 5, (int) row.y() + 3, 0xFFBC9E67);

        if (module.expanded() && settings.height() > 0.0) {
            context.fill((int) settings.x(), (int) settings.y(), (int) settings.right(), (int) settings.bottom(), 0xC0161C25);
            context.drawBorder((int) settings.x(), (int) settings.y(), (int) settings.width(), (int) settings.height(), 0x669E6B2C);
            drawModuleSettings(context, module, settings);
        }
    }

    private void drawModuleSettings(DrawContext context, GuiModuleFrame module, GuiRect settings) {
        StringBuilder builder = new StringBuilder();
        builder.append(module.settingCount()).append(module.settingCount() == 1 ? " setting" : " settings");
        if (module.favourite()) {
            builder.append(" | favourited");
        }
        Integer bound = moduleBinds.get(module.id());
        if (bound != null) {
            builder.append(" | bind ").append(bound);
        }
        context.drawTextWithShadow(textRenderer, Text.literal(builder.toString()), (int) settings.x() + 5, (int) settings.y() + 3, 0xFFD9C59C);
        if (module.settingCount() > 0) {
            double lineY = settings.y() + 14.0;
            for (int i = 0; i < module.settingCount(); i++) {
                double top = lineY + i * 11.0 * uiScale;
                context.fill((int) settings.x() + 5, (int) top, (int) settings.right() - 5, (int) (top + 7.0 * uiScale), 0x88202A35);
            }
        }
    }

    private void renderNotifications(DrawContext context, float delta) {
        long now = System.currentTimeMillis();
        notifications.removeIf(entry -> now - entry.createdAtMs > entry.durationMs);
        double y = height - 22.0 * uiScale;
        for (int i = notifications.size() - 1; i >= 0 && i >= notifications.size() - 4; i--) {
            NotificationEntry entry = notifications.get(i);
            double age = (now - entry.createdAtMs) / (double) entry.durationMs;
            double fade = clamp(1.0 - age, 0.0, 1.0);
            double slide = (1.0 - animation) * 10.0 * (1.0 - fade);
            String text = entry.text;
            int textWidth = textRenderer.getWidth(text);
            int boxWidth = (int) (textWidth + 16.0 * uiScale);
            int boxHeight = (int) (16.0 * uiScale);
            int x = this.width - boxWidth - (int) (10.0 * uiScale);
            int yy = (int) y + (int) slide;
            int background = tinted(0x1B222E, opacity * fade);
            context.fill(x, yy, x + boxWidth, yy + boxHeight, background);
            context.drawBorder(x, yy, boxWidth, boxHeight, tinted(0xB07D5B2C, fade));
            context.drawTextWithShadow(textRenderer, Text.literal(text), x + 8, yy + 4, tinted(0xF5E8CE, fade));
            y -= (boxHeight + 4.0);
        }
    }

    private void renderModal(DrawContext context, GuiViewport viewport, int mouseX, int mouseY) {
        GuiSize modalSize = new GuiSize(Math.min(viewport.uiWidth() * 0.58, 180.0), Math.min(viewport.uiHeight() * 0.34, 96.0));
        GuiRect modal = GuiLayoutEngine.placeModal(viewport, modalSize, POLICY);
        GuiRect screen = toScreen(modal);
        context.fill(0, 0, this.width, this.height, 0xAA070A0D);
        context.fill((int) screen.x(), (int) screen.y(), (int) screen.right(), (int) screen.bottom(), 0xF0181E26);
        context.drawBorder((int) screen.x(), (int) screen.y(), (int) screen.width(), (int) screen.height(), 0xE0D39E53);
        String title = bindCaptureModuleId.isBlank() ? "Modal" : "Bind capture";
        context.drawTextWithShadow(textRenderer, Text.literal(title), (int) screen.x() + 8, (int) screen.y() + 6, 0xFFF8F1DE);
        String line = bindCaptureModuleId.isBlank()
                ? "Press Escape to dismiss"
                : "Press a key to bind " + bindCaptureModuleId + " or Escape to cancel";
        context.drawTextWithShadow(textRenderer, Text.literal(line), (int) screen.x() + 8, (int) screen.y() + 22, 0xFFD9C59C);
    }

    private void renderHoverTooltip(DrawContext context, GuiViewport viewport, int mouseX, int mouseY) {
        GuiPoint uiMouse = toUi(mouseX, mouseY);
        HitResult hit = hitTest(ensureSnapshot(), uiMouse);
        String text = tooltipText(hit);
        if (text.isBlank()) {
            return;
        }
        double width = Math.max(128.0, textRenderer.getWidth(text) + 14.0);
        double lines = text.split("\\n").length;
        GuiRect tooltip = GuiLayoutEngine.placeTooltip(viewport, uiMouse.translate(12.0, 12.0), new GuiSize(width, 18.0 + lines * 12.0), POLICY);
        GuiRect screen = toScreen(tooltip);
        context.fill((int) screen.x(), (int) screen.y(), (int) screen.right(), (int) screen.bottom(), tinted(0x171E28, opacity));
        context.drawBorder((int) screen.x(), (int) screen.y(), (int) screen.width(), (int) screen.height(), 0xD0D39E53);
        int lineY = (int) screen.y() + 5;
        for (String line : text.split("\\n")) {
            context.drawTextWithShadow(textRenderer, Text.literal(line), (int) screen.x() + 7, lineY, 0xFFF7E8C9);
            lineY += 10;
        }
    }

    private void drawControlGlyph(DrawContext context, GuiPanelFrame frame, boolean toolbar) {
        GuiRect collapse = toScreen(frame.collapseHitbox());
        String glyph = frame.collapsed() ? "+" : "-";
        context.drawTextWithShadow(textRenderer, Text.literal(glyph), (int) collapse.x() + 3, (int) collapse.y() - 1, 0xFFF7E8C9);
        if (!toolbar) {
            return;
        }
        GuiRect search = toScreen(frame.searchHitbox());
        context.drawTextWithShadow(textRenderer, Text.literal("/"), (int) search.right() - 12, (int) search.y() + 4, 0xFFC8B28B);
    }

    private void drawChip(DrawContext context, double x, double y, double width, double height, String label, int color) {
        context.fill((int) x, (int) y, (int) (x + width), (int) (y + height), color);
        context.drawBorder((int) x, (int) y, (int) width, (int) height, 0x88E0B164);
        context.drawTextWithShadow(textRenderer, Text.literal(label), (int) x + 6, (int) y + 3, 0xFFF8EEDC);
    }

    private void togglePanelCollapse(String panelId) {
        List<SavedPanelLayout> updated = new ArrayList<>();
        boolean changed = false;
        for (SavedPanelLayout panel : savedLayout.panels()) {
            if (panel.panelId().equals(panelId)) {
                boolean collapsed = !panel.collapsed();
                double height = collapsed ? POLICY.headerHeight() : Math.max(panel.height(), POLICY.minPanelHeight());
                updated.add(new SavedPanelLayout(
                        panel.panelId(),
                        panel.x(),
                        panel.y(),
                        panel.width(),
                        height,
                        collapsed,
                        panel.scrollOffset(),
                        panel.zOrder(),
                        panel.expandedModuleIds()));
                changed = true;
            } else {
                updated.add(panel);
            }
        }
        if (changed) {
            savedLayout = savedLayout.withPanels(updated);
        }
        saveCurrentState();
        notifications.add(NotificationEntry.info("Panel " + panelId + " toggled"));
    }

    private void toggleModule(String moduleId) {
        ModuleRuntime runtime = moduleSource.runtime(moduleId);
        if (runtime.isEnabled()) {
            runtime.disable();
            notifications.add(NotificationEntry.info("Disabled " + runtime.descriptor().name()));
        } else {
            runtime.enable();
            notifications.add(NotificationEntry.info("Enabled " + runtime.descriptor().name()));
        }
    }

    private void toggleModuleExpansion(String moduleId) {
        ModuleRuntime runtime = moduleSource.runtime(moduleId);
        String owningPanelId = "panel-" + runtime.descriptor().category().name().toLowerCase(Locale.ROOT);
        if (!expandedModuleIds.add(moduleId)) {
            expandedModuleIds.remove(moduleId);
        }
        List<SavedPanelLayout> updated = new ArrayList<>();
        for (SavedPanelLayout panel : savedLayout.panels()) {
            List<String> modules = new ArrayList<>(panel.expandedModuleIds());
            if (panel.panelId().equals(owningPanelId)) {
                if (modules.contains(moduleId)) {
                    modules.remove(moduleId);
                } else {
                    modules.add(moduleId);
                }
            }
            updated.add(new SavedPanelLayout(panel.panelId(), panel.x(), panel.y(), panel.width(), panel.height(), panel.collapsed(), panel.scrollOffset(), panel.zOrder(), modules));
        }
        savedLayout = savedLayout.withPanels(updated);
        notifications.add(NotificationEntry.info("Expanded " + moduleId));
        saveCurrentState();
    }

    private void startBindCapture(String moduleId) {
        bindCaptureModuleId = moduleId;
        modalOpen = true;
        notifications.add(NotificationEntry.info("Bind capture started for " + moduleId));
    }

    private void cycleToolbarSetting(String settingId, int direction) {
        if ("ui-scale".equals(settingId)) {
            uiScale = clamp(uiScale + direction * 0.05, 0.65, 1.60);
        } else if ("opacity".equals(settingId)) {
            opacity = clamp(opacity + direction * 0.05, 0.35, 1.0);
        } else if ("animation".equals(settingId)) {
            animation = clamp(animation + direction * 0.05, 0.20, 1.0);
        }
        saveCurrentState();
    }

    private void adjustPanelScroll(String panelId, double delta) {
        if (savedLayout.panels().isEmpty()) {
            return;
        }
        List<SavedPanelLayout> updated = new ArrayList<>();
        for (SavedPanelLayout panel : savedLayout.panels()) {
            if (panel.panelId().equals(panelId)) {
                double scroll = Math.max(0.0, panel.scrollOffset() - delta);
                GuiPanelFrame frame = findFrame(panelId);
                if (frame != null) {
                    scroll = Math.min(scroll, frame.scrollExtent());
                }
                updated.add(new SavedPanelLayout(panel.panelId(), panel.x(), panel.y(), panel.width(), panel.height(), panel.collapsed(), scroll, panel.zOrder(), panel.expandedModuleIds()));
            } else {
                updated.add(panel);
            }
        }
        savedLayout = savedLayout.withPanels(updated);
        saveCurrentState();
    }

    private void moveDraggedPanel(double mouseX, double mouseY) {
        if (draggingPanelId.isBlank()) {
            return;
        }
        GuiPoint uiMouse = toUi(mouseX, mouseY);
        GuiPanelFrame frame = findFrame(draggingPanelId);
        if (frame == null) {
            return;
        }
        GuiRect bounds = frame.bounds();
        double x = uiMouse.x() - dragOffset.x();
        double y = uiMouse.y() - dragOffset.y();
        List<SavedPanelLayout> updated = new ArrayList<>();
        for (SavedPanelLayout panel : savedLayout.panels()) {
            if (panel.panelId().equals(draggingPanelId)) {
                updated.add(new SavedPanelLayout(panel.panelId(), x, y, bounds.width(), bounds.height(), panel.collapsed(), panel.scrollOffset(), panel.zOrder(), panel.expandedModuleIds()));
            } else {
                updated.add(panel);
            }
        }
        savedLayout = savedLayout.withPanels(updated);
        focusedPanelId = draggingPanelId;
        saveCurrentState();
    }

    private GuiLayoutSnapshot recalculateLayout() {
        return recalculateLayout(viewport());
    }

    private GuiLayoutSnapshot recalculateLayout(GuiViewport viewport) {
        GuiRuntimeState runtime = new GuiRuntimeState(
                searchQuery,
                favoritesOnly,
                activeProfileId,
                Set.copyOf(favourites),
                expandedPanelIds,
                expandedModuleIds,
                focusedPanelId,
                Optional.empty(),
                Optional.empty(),
                modalOpen ? Optional.of(new GuiSize(180.0, 96.0)) : Optional.empty());
        GuiLayoutRequest request = new GuiLayoutRequest(viewport, panelSpecs, savedLayout.withSearchQuery(searchQuery).withSelectedProfileId(activeProfileId), runtime, POLICY, DEFAULT_TEXT);
        GuiLayoutSnapshot snapshot = GuiLayoutEngine.layout(request);
        savedLayout = snapshot.effectiveLayout();
        syncToolbarStateFromSavedLayout();
        return snapshot;
    }

    private GuiLayoutSnapshot ensureSnapshot() {
        if (lastSnapshot == null) {
            lastSnapshot = recalculateLayout();
        }
        return lastSnapshot;
    }

    private GuiPanelFrame findFrame(String panelId) {
        GuiLayoutSnapshot snapshot = ensureSnapshot();
        for (GuiPanelFrame frame : snapshot.panels()) {
            if (frame.id().equals(panelId)) {
                return frame;
            }
        }
        return null;
    }

    private void saveCurrentState() {
        ProfileState profile = profiles.get(activeProfileId);
        if (profile == null) {
            return;
        }
        profile.layout = savedLayout;
        profile.uiScale = uiScale;
        profile.opacity = opacity;
        profile.animation = animation;
        profile.searchQuery = searchQuery;
        profile.favoritesOnly = favoritesOnly;
        profile.favourites = new LinkedHashSet<>(favourites);
    }

    private void applyProfile(String profileId) {
        ProfileState profile = profiles.get(profileId);
        if (profile == null) {
            return;
        }
        activeProfileId = profileId;
        savedLayout = profile.layout.sanitise();
        uiScale = profile.uiScale;
        opacity = profile.opacity;
        animation = profile.animation;
        searchQuery = profile.searchQuery;
        favoritesOnly = profile.favoritesOnly;
        favourites.clear();
        favourites.addAll(profile.favourites);
        focusedPanelId = "";
        draggingPanelId = "";
        bindCaptureModuleId = "";
        modalOpen = false;
        expandedPanelIds.clear();
        expandedModuleIds.clear();
    }

    private void syncToolbarStateFromSavedLayout() {
        saveCurrentState();
    }

    private GuiViewport viewport() {
        MinecraftClient client = this.client;
        int framebufferWidth = client == null ? this.width : client.getWindow().getFramebufferWidth();
        int framebufferHeight = client == null ? this.height : client.getWindow().getFramebufferHeight();
        int minecraftGuiScale = client == null ? 1 : Math.max(1, (int) Math.round(client.getWindow().getScaleFactor()));
        return new GuiViewport(framebufferWidth, framebufferHeight, minecraftGuiScale, uiScale);
    }

    private GuiPoint toUi(double screenX, double screenY) {
        return new GuiPoint(screenX / uiScale, screenY / uiScale);
    }

    private GuiRect toScreen(GuiRect uiRect) {
        return new GuiRect(uiRect.x() * uiScale, uiRect.y() * uiScale, uiRect.width() * uiScale, uiRect.height() * uiScale);
    }

    private HitResult hitTest(GuiLayoutSnapshot snapshot, GuiPoint uiMouse) {
        for (int i = snapshot.panels().size() - 1; i >= 0; i--) {
            GuiPanelFrame panel = snapshot.panels().get(i);
            if (!panel.bounds().contains(uiMouse)) {
                continue;
            }
            if (panel.headerHitbox().contains(uiMouse)) {
                return new HitResult(HitKind.PANEL_HEADER, panel.id(), panel.id(), panel.bounds(), "");
            }
            if (panel.searchHitbox().contains(uiMouse)) {
                return new HitResult(HitKind.TOOLBAR_SEARCH, panel.id(), panel.id(), panel.searchHitbox(), "search");
            }
            for (GuiModuleFrame module : panel.moduleFrames()) {
                if (module.hitbox().contains(uiMouse)) {
                    return new HitResult(HitKind.PANEL_MODULE, panel.id(), module.id(), module.hitbox(), module.id());
                }
            }
            if ("toolbar".equals(panel.id())) {
                return toolbarHit(panel, uiMouse);
            }
            return new HitResult(HitKind.PANEL_BODY, panel.id(), panel.id(), panel.contentBounds(), "");
        }
        if (modalOpen) {
            GuiViewport viewport = viewport();
            GuiRect modal = GuiLayoutEngine.placeModal(viewport, new GuiSize(180.0, 96.0), POLICY);
            if (modal.contains(uiMouse)) {
                return new HitResult(HitKind.MODAL, "modal", "modal", modal, "modal");
            }
        }
        return new HitResult(HitKind.NONE, "", "", new GuiRect(0.0, 0.0, 0.0, 0.0), "");
    }

    private HitResult toolbarHit(GuiPanelFrame panel, GuiPoint uiMouse) {
        GuiRect content = panel.contentBounds();
        double chipY = content.y() + frameScale(27.0);
        double chipX = content.x() + frameScale(8.0);
        GuiRect favourites = new GuiRect(chipX, chipY, frameScale(70.0), frameScale(16.0));
        GuiRect uiScaleChip = new GuiRect(chipX + frameScale(78.0), chipY, frameScale(90.0), frameScale(16.0));
        GuiRect opacityChip = new GuiRect(chipX + frameScale(176.0), chipY, frameScale(96.0), frameScale(16.0));
        GuiRect animationChip = new GuiRect(chipX + frameScale(280.0), chipY, frameScale(108.0), frameScale(16.0));
        GuiRect profilesBand = new GuiRect(content.x() + frameScale(8.0), chipY + frameScale(22.0), content.width() - frameScale(16.0), frameScale(20.0));
        if (favourites.contains(uiMouse)) {
            return new HitResult(HitKind.TOOLBAR_FAVOURITES, panel.id(), "favourites", favourites, "favourites");
        }
        if (uiScaleChip.contains(uiMouse)) {
            return new HitResult(HitKind.TOOLBAR_SETTING, panel.id(), "ui-scale", uiScaleChip, "ui-scale");
        }
        if (opacityChip.contains(uiMouse)) {
            return new HitResult(HitKind.TOOLBAR_SETTING, panel.id(), "opacity", opacityChip, "opacity");
        }
        if (animationChip.contains(uiMouse)) {
            return new HitResult(HitKind.TOOLBAR_SETTING, panel.id(), "animation", animationChip, "animation");
        }
        int index = 0;
        double cursor = profilesBand.x();
        for (ProfileState profile : profiles.values()) {
            double width = Math.max(frameScale(52.0), textWidth(profile.name) + frameScale(16.0));
            GuiRect chip = new GuiRect(cursor, profilesBand.y(), width, frameScale(16.0));
            if (chip.contains(uiMouse)) {
                return new HitResult(HitKind.PROFILE_CHIP, panel.id(), profile.id, chip, profile.id);
            }
            cursor += width + frameScale(6.0);
            index++;
        }
        if (panel.searchHitbox().contains(uiMouse)) {
            return new HitResult(HitKind.TOOLBAR_SEARCH, panel.id(), panel.id(), panel.searchHitbox(), "search");
        }
        return new HitResult(HitKind.PANEL_BODY, panel.id(), panel.id(), content, "");
    }

    private double frameScale(double value) {
        return value * uiScale;
    }

    private double textWidth(String text) {
        MinecraftClient client = this.client;
        if (client == null) {
            return text.length() * 6.0;
        }
        return client.textRenderer.getWidth(text);
    }

    private String tooltipText(HitResult hit) {
        if (hit.kind == HitKind.PANEL_MODULE) {
            ModuleRuntime runtime = moduleSource.runtime(hit.targetId);
            ModuleDescriptor descriptor = runtime.descriptor();
            String settings = descriptor.settings().isEmpty()
                    ? "No settings"
                    : descriptor.settings().stream().map(ModuleSetting::name).reduce((left, right) -> left + " | " + right).orElse("No settings");
            return descriptor.name() + "\n" + descriptor.description() + "\n" + settings;
        }
        if (hit.kind == HitKind.PANEL_HEADER) {
            return "Drag to move, right-click to collapse";
        }
        if (hit.kind == HitKind.TOOLBAR_SEARCH) {
            return "Type to search modules";
        }
        if (hit.kind == HitKind.PROFILE_CHIP) {
            return "Switch profile: " + hit.targetId;
        }
        if (hit.kind == HitKind.TOOLBAR_SETTING) {
            return "Adjust " + hit.settingId;
        }
        if (hit.kind == HitKind.TOOLBAR_FAVOURITES) {
            return "Toggle favourites filter";
        }
        return "";
    }

    private int categoryAccent(String id) {
        int hash = id.hashCode();
        int channel = 0x48 + Math.abs(hash % 72);
        int r = 0xB8 + (channel % 28);
        int g = 0x6D + (Math.abs(hash / 7) % 28);
        int b = 0x2D + (Math.abs(hash / 11) % 22);
        return 0xD0000000 | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private int tinted(int rgb, double alphaFactor) {
        int alpha = (int) (clamp(alphaFactor, 0.0, 1.0) * 255.0);
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }

    private int tint(int color, double lighten) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        r = clampChannel(r + (int) (255 * lighten));
        g = clampChannel(g + (int) (255 * lighten));
        b = clampChannel(b + (int) (255 * lighten));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int clampChannel(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private String formatPercent(double value) {
        return String.format(Locale.ROOT, "%.0f%%", value * 100.0);
    }

    private List<GuiPanelSpec> buildPanelSpecs(Collection<ModuleRuntime> runtimes) {
        Map<ModuleCategory, List<GuiModuleSpec>> byCategory = new LinkedHashMap<>();
        for (ModuleCategory category : ModuleCategory.values()) {
            byCategory.put(category, new ArrayList<>());
        }
        for (ModuleRuntime runtime : runtimes) {
            ModuleDescriptor descriptor = runtime.descriptor();
            byCategory.get(descriptor.category()).add(new GuiModuleSpec(
                    descriptor.slug(),
                    descriptor.name(),
                    descriptor.category().displayName(),
                    descriptor.description(),
                    descriptor.settings().size(),
                    !descriptor.settings().isEmpty()));
        }

        List<GuiPanelSpec> panels = new ArrayList<>();
        panels.add(new GuiPanelSpec(
                "toolbar",
                "WitchAssist",
                new GuiPoint(12.0, 12.0),
                new GuiSize(360.0, 88.0),
                List.of(),
                true,
                false,
                true,
                true,
                true));
        int index = 0;
        for (ModuleCategory category : ModuleCategory.values()) {
            List<GuiModuleSpec> modules = byCategory.getOrDefault(category, List.of());
            panels.add(new GuiPanelSpec(
                    "panel-" + category.name().toLowerCase(Locale.ROOT),
                    category.displayName(),
                    new GuiPoint(12.0 + (index % 4) * 202.0, 106.0 + (index / 4) * 84.0),
                    new GuiSize(196.0, 78.0),
                    modules,
                    true,
                    true,
                    false,
                    false,
                    false));
            index++;
        }
        return List.copyOf(panels);
    }

    private void saveProfile(String profileId) {
        ProfileState profile = profiles.get(profileId);
        if (profile == null) {
            return;
        }
        profile.layout = savedLayout;
        profile.uiScale = uiScale;
        profile.opacity = opacity;
        profile.animation = animation;
        profile.searchQuery = searchQuery;
        profile.favoritesOnly = favoritesOnly;
        profile.favourites = new LinkedHashSet<>(favourites);
    }

    private void moveProfileStateIntoLive(ProfileState profile) {
        savedLayout = profile.layout.sanitise();
        uiScale = profile.uiScale;
        opacity = profile.opacity;
        animation = profile.animation;
        searchQuery = profile.searchQuery;
        favoritesOnly = profile.favoritesOnly;
        favourites.clear();
        favourites.addAll(profile.favourites);
    }

    private void loadProfile(String profileId) {
        ProfileState profile = profiles.get(profileId);
        if (profile == null) {
            return;
        }
        activeProfileId = profileId;
        moveProfileStateIntoLive(profile);
        focusedPanelId = "";
        draggingPanelId = "";
        bindCaptureModuleId = "";
        searchFocused = false;
        modalOpen = false;
        expandedPanelIds.clear();
        expandedModuleIds.clear();
    }

    private static final class ModulePlatformSource implements GuiModuleSource {
        private final ModulePlatform platform;

        private ModulePlatformSource(ModulePlatform platform) {
            this.platform = Objects.requireNonNull(platform, "platform");
        }

        @Override
        public Collection<ModuleRuntime> runtimes() {
            return platform.runtimes();
        }

        @Override
        public ModuleRuntime runtime(String slug) {
            for (ModuleRuntime runtime : platform.runtimes()) {
                if (runtime.descriptor().slug().equals(slug) || runtime.descriptor().name().equalsIgnoreCase(slug)) {
                    return runtime;
                }
            }
            throw new IllegalArgumentException("Unknown module slug: " + slug);
        }

        @Override
        public void panicAll(String reason) {
            platform.panicAll(reason);
        }
    }

    private static final class ProfileState {
        private final String id;
        private final String name;
        private SavedGuiLayout layout;
        private double uiScale;
        private double opacity;
        private double animation;
        private LinkedHashSet<String> favourites = new LinkedHashSet<>();
        private String searchQuery = "";
        private boolean favoritesOnly;

        private ProfileState(String id, String name, SavedGuiLayout layout, double uiScale, double opacity, double animation) {
            this.id = id;
            this.name = name;
            this.layout = layout;
            this.uiScale = uiScale;
            this.opacity = opacity;
            this.animation = animation;
        }
    }

    private record NotificationEntry(String text, long createdAtMs, long durationMs) {
        private static NotificationEntry info(String text) {
            return new NotificationEntry(text, System.currentTimeMillis(), 3000L);
        }
    }

    private record HitResult(HitKind kind, String panelId, String targetId, GuiRect bounds, String settingId) {
    }

    private enum HitKind {
        NONE,
        PANEL_HEADER,
        PANEL_BODY,
        PANEL_MODULE,
        TOOLBAR_SEARCH,
        TOOLBAR_FAVOURITES,
        TOOLBAR_SETTING,
        PROFILE_CHIP,
        MODAL
    }
}

interface GuiModuleSource {
    Collection<ModuleRuntime> runtimes();

    ModuleRuntime runtime(String slug);

    void panicAll(String reason);
}
