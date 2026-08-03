package meteordevelopment.meteorclient.gui.screens;

import com.mojang.blaze3d.platform.MacosUtil;
import com.mojang.datafixers.util.Pair;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.containers.*;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.macros.Macro;
import meteordevelopment.meteorclient.systems.macros.Macros;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;
import static org.lwjgl.glfw.GLFW.*;

public class NeverloseMainScreen extends TabScreen {
    private final List<Category> categories;
    private Category selectedCategory;
    private WVerticalList contentList;
    private WTextBox searchBox;
    private String currentSection = "modules";
    private boolean searchMode = false;

    // Tabs: Modules, Settings(配置), Gui(界面设置), HUD, Friends(好友), Macros(宏)
    private static final String[] TAB_NAMES = {"Modules", "Settings", "Gui", "HUD", "Friends", "Macros"};
    private static final String[] TAB_SECTIONS = {"modules", "config", "gui", "hud", "friends", "macros"};

    // Glass panel colors
    private static final Color PANEL_BG = new Color(14, 14, 20, 200);
    private static final Color PANEL_BORDER = new Color(255, 255, 255, 25);
    private static final Color TITLE_BG = new Color(18, 18, 28, 200);

    public NeverloseMainScreen(GuiTheme theme) {
        super(theme, Tabs.get().get(0));
        categories = new ArrayList<>();
        for (Category cat : Modules.loopCategories()) {
            categories.add(cat);
        }
        if (!categories.isEmpty()) {
            selectedCategory = categories.get(0);
        }
    }

    @Override
    public void initWidgets() {
        clear();

        // Custom glass panel — no purple header bar
        WPanel panel = new WPanel();
        add(panel).center();

        // === Title row: "Meteor" (large, top-left) + tabs (right-aligned) ===
        WHorizontalList titleRow = panel.add(theme.horizontalList()).expandX().widget();

        // Large Meteor title, offset slightly down from top
        WLabel meteorTitle = titleRow.add(theme.label("Meteor", true)).pad(theme.scale(8)).widget();
        titleRow.add(theme.label("")).expandX();

        // Tabs right-aligned
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            WButton btn = titleRow.add(theme.button(TAB_NAMES[i])).widget();
            btn.tooltip = TAB_NAMES[i];
            btn.action = () -> switchTab(idx);
        }

        panel.add(theme.horizontalSeparator()).expandX();

        // === Main area: sidebar + content ===
        WHorizontalList mainArea = panel.add(theme.horizontalList()).expandX().widget();

        // Left sidebar
        WVerticalList sidebar = mainArea.add(theme.verticalList()).top().widget();
        sidebar.spacing = 2;

        if (currentSection.equals("modules") || searchMode) {
            for (Category cat : categories) {
                WButton btn = sidebar.add(theme.button(cat.name)).expandX().widget();
                btn.minWidth = 80;
                final Category c = cat;
                btn.action = () -> switchCategory(c);
            }
            sidebar.add(theme.horizontalSeparator()).expandX();
        }

        WButton searchBtn = sidebar.add(theme.button("Search")).expandX().widget();
        searchBtn.action = this::enterSearchMode;

        // Right content — sized to fit 5 columns of modules, no excess width
        WView contentArea = mainArea.add(theme.view()).expandX().top().widget();
        contentArea.scrollOnlyWhenMouseOver = true;
        contentArea.hasScrollBar = true;
        // Width: just enough for 5 module columns (~100px each + padding)
        contentArea.minWidth = theme.scale(540);
        // Height: ~8 rows visible for comfortable reading
        contentArea.maxHeight = theme.scale(400);

        contentList = theme.verticalList();
        contentList.spacing = 4;
        contentArea.add(contentList).expandX();

        loadSectionContent();

        // Player username at bottom-left
        panel.add(theme.horizontalSeparator()).expandX();
        String username = mc.getUser() != null ? mc.getUser().getName() : "Player";
        WHorizontalList bottomBar = panel.add(theme.horizontalList()).expandX().widget();
        bottomBar.add(theme.label(username)).pad(theme.scale(4));
        bottomBar.add(theme.label("")).expandX();
    }

    private void switchCategory(Category category) {
        searchMode = false;
        selectedCategory = category;
        currentSection = "modules";
        rebuildContent();
    }

    private void switchTab(int index) {
        if (index < 0 || index >= TAB_SECTIONS.length) return;
        searchMode = false;
        currentSection = TAB_SECTIONS[index];
        rebuildContent();
    }

    private void rebuildContent() {
        if (contentList == null) return;
        contentList.clear();
        loadSectionContent();
    }

    private void loadSectionContent() {
        switch (currentSection) {
            case "modules" -> loadCategoryModules();
            case "config" -> loadConfigSettings();
            case "gui" -> loadGuiSettings();
            case "hud" -> loadHudSettings();
            case "friends" -> loadFriends();
            case "macros" -> loadMacros();
            default -> loadCategoryModules();
        }
    }

    private void addContentHeader(String title) {
        contentList.add(theme.label(title, true)).pad(theme.scale(6));
        contentList.add(theme.horizontalSeparator()).expandX();
    }

    private void loadCategoryModules() {
        if (selectedCategory == null) {
            contentList.add(theme.label("No categories available.")).pad(theme.scale(10));
            return;
        }
        addContentHeader(selectedCategory.name.toUpperCase());

        List<Module> modules = getModulesForCategory(selectedCategory);
        List<Module> visible = new ArrayList<>();
        for (Module m : modules) {
            if (!Config.get().hiddenModules.get().contains(m)) visible.add(m);
        }
        if (visible.isEmpty()) {
            contentList.add(theme.label("No modules in this category.")).pad(theme.scale(10));
            return;
        }

        // 5 columns per row with large horizontal spacing
        WTable table = contentList.add(theme.table()).expandX().widget();
        int col = 0;
        int maxCols = 5;
        for (Module module : visible) {
            table.add(theme.module(module)).padHorizontal(theme.scale(10)).padVertical(theme.scale(4));
            col++;
            if (col >= maxCols) {
                table.row();
                col = 0;
            }
        }
    }

    private void loadConfigSettings() {
        addContentHeader("SETTINGS");
        Config.get().settings.onActivated();
        contentList.add(theme.settings(Config.get().settings)).expandX();
    }

    private void loadGuiSettings() {
        addContentHeader("GUI SETTINGS");
        theme.settings.onActivated();
        contentList.add(theme.settings(theme.settings)).expandX();
    }

    private void loadHudSettings() {
        addContentHeader("HUD");
        Hud hud = Hud.get();
        hud.settings.onActivated();
        contentList.add(theme.settings(hud.settings)).expandX();
        contentList.add(theme.horizontalSeparator()).expandX().padVertical(theme.scale(6));
        WButton openEditor = contentList.add(theme.button("Open HUD Editor")).expandX().widget();
        openEditor.action = () -> mc.gui.setScreen(new meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen(theme));
    }

    private void loadFriends() {
        addContentHeader("FRIENDS");
        Friends friends = Friends.get();
        int count = 0;
        for (Friend f : friends) count++;
        contentList.add(theme.label(count + " friend" + (count == 1 ? "" : "s"))).pad(theme.scale(8));
        contentList.add(theme.horizontalSeparator()).expandX();
        for (Friend friend : friends) {
            contentList.add(theme.label(friend.getName())).expandX().pad(theme.scale(4));
        }
        contentList.add(theme.horizontalSeparator()).expandX();
        WTextBox nameBox = contentList.add(theme.textBox("", "Add friend...")).expandX().widget();
        nameBox.setFocused(true);
    }

    private void loadMacros() {
        addContentHeader("MACROS");
        Macros macros = Macros.get();
        int count = 0;
        for (var m : macros) count++;
        contentList.add(theme.label(count + " macro" + (count == 1 ? "" : "s"))).pad(theme.scale(8));
        contentList.add(theme.horizontalSeparator()).expandX();

        if (!macros.isEmpty()) {
            WTable table = contentList.add(theme.table()).expandX().widget();
            for (var macro : macros) {
                table.add(theme.label(macro.name.get() + " (" + macro.keybind.get() + ")"));
                table.row();
            }
        }

        contentList.add(theme.horizontalSeparator()).expandX();
        WButton createBtn = contentList.add(theme.button("Create")).expandX().widget();
        createBtn.action = () -> mc.gui.setScreen(new EditMacroScreen(theme));
    }

    private void enterSearchMode() {
        searchMode = true;
        contentList.clear();
        addContentHeader("SEARCH");
        searchBox = contentList.add(theme.textBox("", "Search modules and settings...")).expandX().minWidth(200).widget();
        searchBox.setFocused(true);
        WVerticalList resultsList = contentList.add(theme.verticalList()).expandX().widget();
        searchBox.action = () -> {
            resultsList.clear();
            fillSearchResults(resultsList, searchBox.get());
        };
    }

    private void fillSearchResults(WVerticalList list, String text) {
        if (text.isEmpty()) return;
        List<Pair<Module, String>> modules = Modules.get().searchTitles(text);
        if (!modules.isEmpty()) {
            list.add(theme.label("Modules")).pad(theme.scale(4));
            int count = 0;
            for (Pair<Module, String> p : modules) {
                if (count >= Config.get().moduleSearchCount.get()) break;
                list.add(theme.module(p.getFirst(), p.getSecond())).expandX();
                count++;
            }
        }
        Set<Module> settings = Modules.get().searchSettingTitles(text);
        if (!settings.isEmpty()) {
            list.add(theme.horizontalSeparator()).expandX();
            list.add(theme.label("Settings")).pad(theme.scale(4));
            int count = 0;
            for (Module module : settings) {
                if (count >= Config.get().moduleSearchCount.get()) break;
                list.add(theme.module(module)).expandX();
                count++;
            }
        }
    }

    private List<Module> getModulesForCategory(Category category) {
        List<Module> modules = new ArrayList<>(Modules.get().getGroup(category));
        modules.sort(Comparator.comparing(m -> m.name));
        return modules;
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent value) {
        if (locked) return false;
        boolean cntrl = MacosUtil.IS_MACOS ? value.modifiers() == GLFW_MOD_SUPER : value.modifiers() == GLFW_MOD_CONTROL;
        if (cntrl && value.key() == GLFW_KEY_F) {
            enterSearchMode();
            return true;
        }
        return super.keyPressed(value);
    }

    @Override
    public boolean toClipboard() {
        return NbtUtils.toClipboard(Modules.get());
    }

    @Override
    public boolean fromClipboard() {
        return NbtUtils.fromClipboard(Modules.get());
    }

    @Override
    public void reload() {
        rebuildContent();
    }

    // Custom glass panel — draggable, no purple
    class WPanel extends WVerticalList {
        private boolean dragging;
        private double dragStartX, dragStartY;
        private double panelStartX, panelStartY;

        @Override
        public void init() {
            spacing = 0;
        }

        @Override
        public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double s = theme.scale(1);
            // Glass background
            renderer.quad(x, y, width, height, PANEL_BG);
            // Top border line
            renderer.quad(x, y, width, s, PANEL_BORDER);
            // Left/right/bottom borders
            renderer.quad(x, y, s, height, PANEL_BORDER);
            renderer.quad(x + width - s, y, s, height, PANEL_BORDER);
            renderer.quad(x, y + height - s, width, s, PANEL_BORDER);
            return super.render(renderer, mouseX, mouseY, delta);
        }

        @Override
        public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
            // Let children handle clicks first
            boolean childHandled = super.onMouseClicked(click, doubled);
            if (childHandled) return true;
            // If no child handled it, start dragging
            if (mouseOver && click.button() == 0 && !doubled) {
                dragging = true;
                dragStartX = click.x();
                dragStartY = click.y();
                return true;
            }
            return false;
        }

        @Override
        public void onMouseMoved(double mouseX, double mouseY, double lastMouseX, double lastMouseY) {
            if (dragging) {
                double deltaX = mouseX - lastMouseX;
                double deltaY = mouseY - lastMouseY;
                move(deltaX, deltaY);
            }
            super.onMouseMoved(mouseX, mouseY, lastMouseX, lastMouseY);
        }

        @Override
        public boolean onMouseReleased(MouseButtonEvent click) {
            if (dragging) {
                dragging = false;
                return true;
            }
            return super.onMouseReleased(click);
        }
    }

    // Edit macro screen — opens when clicking Create
    private static class EditMacroScreen extends meteordevelopment.meteorclient.gui.screens.EditSystemScreen<Macro> {
        public EditMacroScreen(GuiTheme theme) {
            super(theme, null, () -> {});
        }

        @Override
        public Macro create() {
            return new Macro();
        }

        @Override
        public boolean save() {
            if (value.name.get().isBlank() || value.messages.get().isEmpty()) return false;
            if (isNew) {
                for (Macro m : Macros.get()) {
                    if (value.equals(m)) return false;
                }
                Macros.get().add(value);
            } else {
                Macros.get().save();
            }
            return true;
        }

        @Override
        public meteordevelopment.meteorclient.settings.Settings getSettings() {
            return value.settings;
        }
    }
}
