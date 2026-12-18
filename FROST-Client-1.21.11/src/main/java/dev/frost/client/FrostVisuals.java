package dev.frost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import org.lwjgl.glfw.GLFW;

/** Lightweight client-side visual overlays. These never modify server state. */
public final class FrostVisuals {
    private FrostVisuals() {}

    public static void render(GuiGraphics g, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (FrostModules.CUSTOM_CROSSHAIR.enabled()) {
            int cx = screenWidth / 2;
            int cy = screenHeight / 2;
            int color = 0xFFE7F6FF;
            g.fill(cx - 7, cy, cx - 3, cy + 1, color);
            g.fill(cx + 4, cy, cx + 8, cy + 1, color);
            g.fill(cx, cy - 7, cx + 1, cy - 3, color);
            g.fill(cx, cy + 4, cx + 1, cy + 8, color);
            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xAA142331);
        }

        if (FrostModules.ARMOR_HUD.enabled()) {
            int x = screenWidth / 2 - 46;
            int y = screenHeight - 58;
            FrostRenderer.panel(g, x - 5, y - 5, 104, 30);
            g.renderItem(mc.player.getItemBySlot(EquipmentSlot.HEAD), x, y);
            g.renderItem(mc.player.getItemBySlot(EquipmentSlot.CHEST), x + 24, y);
            g.renderItem(mc.player.getItemBySlot(EquipmentSlot.LEGS), x + 48, y);
            g.renderItem(mc.player.getItemBySlot(EquipmentSlot.FEET), x + 72, y);
        }

        if (FrostModules.KEYSTROKES.enabled()) {
            int x = screenWidth - 94;
            int y = screenHeight - 92;
            FrostRenderer.panel(g, x - 5, y - 5, 84, 82);
            keyTile(g, "W", x + 24, y, FrostModules.isKeyDown(GLFW.GLFW_KEY_W));
            keyTile(g, "A", x, y + 24, FrostModules.isKeyDown(GLFW.GLFW_KEY_A));
            keyTile(g, "S", x + 24, y + 24, FrostModules.isKeyDown(GLFW.GLFW_KEY_S));
            keyTile(g, "D", x + 48, y + 24, FrostModules.isKeyDown(GLFW.GLFW_KEY_D));
            keyTile(g, "SPACE", x, y + 48, FrostModules.isKeyDown(GLFW.GLFW_KEY_SPACE), 72);
        }

        if (FrostModules.TARGET_HUD.enabled()) {
            Player target = mc.level.getEntitiesOfClass(Player.class,
                            mc.player.getBoundingBox().inflate(12.0),
                            p -> p != mc.player && p.isAlive() && !p.isSpectator())
                    .stream().min(Comparator.comparingDouble(mc.player::distanceTo)).orElse(null);
            if (target != null) {
                String health = String.format(java.util.Locale.ROOT, "%.1f HP", target.getHealth());
                int width = Math.max(mc.font.width(target.getName()) + 20, mc.font.width(health) + 20);
                int x = 14;
                int y = screenHeight / 2 + 34;
                FrostRenderer.panel(g, x, y, width, 38);
                FrostRenderer.text(g, target.getName().getString(), x + 10, y + 7, FrostRenderer.TEXT);
                FrostRenderer.text(g, health, x + 10, y + 21, FrostRenderer.ACCENT);
            }
        }
    }
    private static void keyTile(GuiGraphics g, String label, int x, int y, boolean pressed) {
        keyTile(g, label, x, y, pressed, 22);
    }

    private static void keyTile(GuiGraphics g, String label, int x, int y, boolean pressed, int width) {
        g.fill(x, y, x + width, y + 20, pressed ? 0xFF315D78 : 0xDD172331);
        int textWidth = Minecraft.getInstance().font.width(label);
        FrostRenderer.text(g, label, x + (width - textWidth) / 2, y + 6,
                pressed ? FrostRenderer.TEXT : FrostRenderer.MUTED);
    }
}
