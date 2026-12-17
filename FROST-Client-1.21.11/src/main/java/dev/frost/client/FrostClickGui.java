package dev.frost.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** FROST's searchable, category-based and touch-friendly module screen. */
public final class FrostClickGui extends Screen {
    private int panelX, panelY, panelW, panelH;
    private int dragX, dragY, scroll;
    private boolean dragging, positioned, waitingForBind, searchFocused;
    private String selectedCategory = "VISUALS";
    private String search = "";
    private FrostModules.Module bindingModule;
    private int bindingHotkeyIndex = -1;

    public FrostClickGui() {
        super(Component.literal("FROST ClickGUI"));
    }

    @Override
    protected void init() {
        panelW = Math.min(540, Math.max(250, width - 20));
        panelH = Math.min(410, Math.max(220, height - 20));
        if (!positioned) {
            panelX = (width - panelW) / 2;
            panelY = (height - panelH) / 2;
            positioned = true;
        } else {
            panelX = Math.max(4, Math.min(width - panelW - 4, panelX));
            panelY = Math.max(4, Math.min(height - panelH - 4, panelY));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x99060B12);
        FrostRenderer.panel(g, panelX, panelY, panelW, panelH);
        FrostRenderer.text(g, "FROST", panelX + 18, panelY + 13, FrostRenderer.TEXT);
        FrostRenderer.text(g, "CLIENT  /  1.21.11", panelX + 83, panelY + 15, FrostRenderer.MUTED);
        FrostRenderer.accentLine(g, panelX, panelY + 37, panelW);

        int tx = panelX + 14;
        int ty = panelY + 48;
        int tabRows = panelW < 480 ? 2 : 1;
        for (String category : FrostModules.CATEGORIES) {
            int tw = Math.max(38, font.width(categoryLabel(category)) + 12);
            if (tx + tw > panelX + panelW - 14) {
                tx = panelX + 14;
                ty += 25;
            }
            boolean active = selectedCategory.equals(category);
            g.fill(tx, ty, tx + tw, ty + 23, active ? 0xFF29465D : FrostRenderer.PANEL_DARK);
            FrostRenderer.text(g, categoryLabel(category), tx + 6, ty + 8, active ? FrostRenderer.ACCENT : FrostRenderer.MUTED);
            tx += tw + 4;
        }

        int searchY = panelY + (tabRows == 2 ? 104 : 79);
        g.fill(panelX + 14, searchY, panelX + panelW - 14, searchY + 24,
                searchFocused ? 0xFF20384B : FrostRenderer.PANEL_DARK);
        String searchLabel = search.isEmpty() ? "Search modules..." : "Search: " + search;
        FrostRenderer.text(g, searchLabel, panelX + 23, searchY + 8,
                search.isEmpty() ? FrostRenderer.MUTED : FrostRenderer.TEXT);

        int rowY = searchY + 33;
        int rowH = 29;
        int maxRows = Math.max(1, (panelY + panelH - 55 - rowY) / rowH);
        if (selectedCategory.equals("HOTKEYS")) {
            int start = Math.min(scroll, Math.max(0, FrostHotkeys.ACTION_IDS.length - maxRows));
            for (int i = start; i < Math.min(FrostHotkeys.ACTION_IDS.length, start + maxRows); i++) {
                int y = rowY + (i - start) * rowH;
                g.fill(panelX + 14, y, panelX + panelW - 14, y + 24, 0xCC182635);
                FrostRenderer.text(g, FrostHotkeys.ACTION_LABELS[i], panelX + 24, y + 8, FrostRenderer.TEXT);
                String key = i == bindingHotkeyIndex ? "PRESS KEY..." : FrostHotkeys.keyName(FrostHotkeys.binding(i));
                FrostRenderer.text(g, key, panelX + panelW - 112, y + 8, FrostRenderer.ACCENT);
            }
        } else {
            List<FrostModules.Module> visible = visibleModules();
            int start = Math.min(scroll, Math.max(0, visible.size() - maxRows));
            if (visible.isEmpty()) {
                FrostRenderer.text(g, "No modules found", panelX + 24, rowY + 8, FrostRenderer.MUTED);
            }
            for (int i = start; i < Math.min(visible.size(), start + maxRows); i++) {
                FrostModules.Module module = visible.get(i);
                boolean hover = mouseX >= panelX + 14 && mouseX <= panelX + panelW - 14
                        && mouseY >= rowY && mouseY <= rowY + 24;
                g.fill(panelX + 14, rowY, panelX + panelW - 14, rowY + 24,
                        hover ? 0xCC26384B : FrostRenderer.PANEL_DARK);
                FrostRenderer.text(g, module.name(), panelX + 24, rowY + 8, FrostRenderer.TEXT);
                String bind = module == bindingModule ? "PRESS KEY..." : keyName(module.keyCode());
                FrostRenderer.text(g, bind, panelX + panelW - 132, rowY + 8,
                        module == bindingModule ? FrostRenderer.ACCENT : FrostRenderer.MUTED);
                FrostRenderer.text(g, module.enabled() ? "ON" : "OFF", panelX + panelW - 48, rowY + 8,
                        module.enabled() ? FrostRenderer.ACCENT : FrostRenderer.MUTED);
                rowY += rowH;
            }
        }

        int footerY = panelY + panelH - 31;
        String controls = "LMB toggle   RMB bind   TYPE search";
        FrostRenderer.text(g, controls, panelX + 16, footerY + 9, FrostRenderer.MUTED);
        String scale = String.format(Locale.ROOT, "HUD %.2f  [-] [+]", FrostHud.scale());
        FrostRenderer.text(g, scale, panelX + panelW - font.width(scale) - 16, footerY + 9, FrostRenderer.ACCENT);
        if (waitingForBind) {
            FrostRenderer.text(g, "Press a key to bind  /  ESC to cancel",
                    panelX + 16, panelY + panelH - 49, FrostRenderer.ACCENT);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private static String categoryLabel(String category) {
        return switch (category) {
            case "VISUALS" -> "VIS";
            case "MOVEMENT" -> "MOVE";
            case "HOTKEYS" -> "KEYS";
            default -> category;
        };
    }

    private List<FrostModules.Module> visibleModules() {
        List<FrostModules.Module> out = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);
        for (FrostModules.Module module : FrostModules.all()) {
            if (module.category().equals(selectedCategory)
                    && (query.isEmpty() || module.name().toLowerCase(Locale.ROOT).contains(query))) {
                out.add(module);
            }
        }
        return out;
    }

    private static String keyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "NONE";
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_A -> "A";
            case GLFW.GLFW_KEY_B -> "B";
            case GLFW.GLFW_KEY_C -> "C";
            case GLFW.GLFW_KEY_D -> "D";
            case GLFW.GLFW_KEY_E -> "E";
            case GLFW.GLFW_KEY_F -> "F";
            case GLFW.GLFW_KEY_G -> "G";
            case GLFW.GLFW_KEY_H -> "H";
            case GLFW.GLFW_KEY_I -> "I";
            case GLFW.GLFW_KEY_J -> "J";
            case GLFW.GLFW_KEY_K -> "K";
            case GLFW.GLFW_KEY_L -> "L";
            case GLFW.GLFW_KEY_M -> "M";
            case GLFW.GLFW_KEY_N -> "N";
            case GLFW.GLFW_KEY_O -> "O";
            case GLFW.GLFW_KEY_P -> "P";
            case GLFW.GLFW_KEY_Q -> "Q";
            case GLFW.GLFW_KEY_R -> "R";
            case GLFW.GLFW_KEY_S -> "S";
            case GLFW.GLFW_KEY_T -> "T";
            case GLFW.GLFW_KEY_U -> "U";
            case GLFW.GLFW_KEY_V -> "V";
            case GLFW.GLFW_KEY_W -> "W";
            case GLFW.GLFW_KEY_X -> "X";
            case GLFW.GLFW_KEY_Y -> "Y";
            case GLFW.GLFW_KEY_Z -> "Z";
            case GLFW.GLFW_KEY_0 -> "0";
            case GLFW.GLFW_KEY_1 -> "1";
            case GLFW.GLFW_KEY_2 -> "2";
            case GLFW.GLFW_KEY_3 -> "3";
            case GLFW.GLFW_KEY_4 -> "4";
            case GLFW.GLFW_KEY_5 -> "5";
            case GLFW.GLFW_KEY_6 -> "6";
            case GLFW.GLFW_KEY_7 -> "7";
            case GLFW.GLFW_KEY_8 -> "8";
            case GLFW.GLFW_KEY_9 -> "9";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L-SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R-SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L-CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R-CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R-ALT";
            default -> "KEY " + key;
        };
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 || button == 1) {
            int tx = panelX + 14;
            int ty = panelY + 48;
            int tabRows = panelW < 480 ? 2 : 1;
            for (String category : FrostModules.CATEGORIES) {
                int tw = Math.max(38, font.width(categoryLabel(category)) + 12);
                if (tx + tw > panelX + panelW - 14) {
                    tx = panelX + 14;
                    ty += 25;
                }
                if (x >= tx && x <= tx + tw && y >= ty && y <= ty + 23) {
                    selectedCategory = category;
                    scroll = 0;
                    searchFocused = false;
                    return true;
                }
                tx += tw + 4;
            }

            int searchY = panelY + (tabRows == 2 ? 104 : 79);
            if (x >= panelX + 14 && x <= panelX + panelW - 14
                    && y >= searchY && y <= searchY + 24) {
                searchFocused = true;
                return true;
            }
            searchFocused = false;

            int rowY = searchY + 33;
            int rowH = 29;
            if (selectedCategory.equals("HOTKEYS")) {
                int maxRows = Math.max(1, (panelY + panelH - 55 - rowY) / rowH);
                int start = Math.min(scroll, Math.max(0, FrostHotkeys.ACTION_IDS.length - maxRows));
                for (int i = start; i < Math.min(FrostHotkeys.ACTION_IDS.length, start + maxRows); i++) {
                    int rowTop = rowY + (i - start) * rowH;
                    if (x >= panelX + 14 && x <= panelX + panelW - 14
                            && y >= rowTop && y <= rowTop + 24) {
                        bindingHotkeyIndex = i;
                        waitingForBind = true;
                        return true;
                    }
                }
            }
            int maxRows = Math.max(1, (panelH - 158) / rowH);
            if (!selectedCategory.equals("HOTKEYS")) {
            List<FrostModules.Module> list = visibleModules();
            int start = Math.min(scroll, Math.max(0, list.size() - maxRows));
            for (int i = start; i < Math.min(list.size(), start + maxRows); i++) {
                FrostModules.Module module = list.get(i);
                if (x >= panelX + 14 && x <= panelX + panelW - 14
                        && y >= rowY && y <= rowY + 24) {
                    if (button == 1) {
                        bindingModule = module;
                        waitingForBind = true;
                    } else {
                        module.toggle();
                    }
                    return true;
                }
                rowY += rowH;
            }
            }

            int footerY = panelY + panelH - 31;
            if (button == 0 && y >= footerY - 3 && y <= footerY + 22) {
                if (x >= panelX + panelW - 62) {
                    FrostHud.setScale(FrostHud.scale() + 0.05f);
                    FrostConfig.save();
                    return true;
                }
                if (x >= panelX + panelW - 105) {
                    FrostHud.setScale(FrostHud.scale() - 0.05f);
                    FrostConfig.save();
                    return true;
                }
            }

            if (button == 0 && y >= panelY && y <= panelY + 38
                    && x >= panelX && x <= panelX + panelW) {
                dragging = true;
                dragX = (int) x - panelX;
                dragY = (int) y - panelY;
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (searchFocused && !waitingForBind && !Character.isISOControl(character)) {
            search += character;
            scroll = 0;
            return true;
        }
        return super.charTyped(character, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (waitingForBind) {
            if (key != GLFW.GLFW_KEY_ESCAPE) {
                if (bindingHotkeyIndex >= 0) FrostHotkeys.setBinding(bindingHotkeyIndex, key);
                else if (bindingModule != null && key != GLFW.GLFW_KEY_RIGHT_CONTROL) {
                    bindingModule.setKeyCode(key);
                }
            }
            waitingForBind = false;
            bindingModule = null;
            bindingHotkeyIndex = -1;
            return true;
        }
        if (searchFocused && key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_CONTROL) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging && button == 0) {
            panelX = Math.max(4, Math.min(width - panelW - 4, (int) x - dragX));
            panelY = Math.max(4, Math.min(height - panelH - 4, (int) y - dragY));
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public void onClose() {
        FrostConfig.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
