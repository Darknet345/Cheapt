package dev.frost.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * FROST's own drawing facade. It owns colors, panel geometry and typography.
 * Minecraft supplies the active frame/context; drawing is intentionally kept
 * behind this class so the visual backend can be replaced independently.
 */
public final class FrostRenderer {
    public static final int PANEL = 0xD9161E2B;
    public static final int PANEL_DARK = 0xE6101722;
    public static final int ACCENT = 0xFF9EDFFF;
    public static final int TEXT = 0xFFF1F7FF;
    public static final int MUTED = 0xFF9AAFC3;
    public static final int OUTLINE = 0x665D8EAD;

    private FrostRenderer() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 1, OUTLINE);
        g.fill(x, y + h - 1, x + w, y + h, 0x443B536B);
    }

    public static void text(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(net.minecraft.client.Minecraft.getInstance().font, value, x, y, color, false);
    }

    public static void accentLine(GuiGraphics g, int x, int y, int width) {
        g.fill(x, y, x + width, y + 2, ACCENT);
    }
}
