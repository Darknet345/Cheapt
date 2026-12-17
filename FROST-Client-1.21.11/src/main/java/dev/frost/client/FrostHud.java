package dev.frost.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.ResourceLocation;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class FrostHud {
    private static float scale = 1.0f;
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private FrostHud() {}
    public static float scale() { return scale; }
    public static void setScale(float value) { scale = Math.max(0.65f, Math.min(1.6f, value)); }

    public static void register() {
        HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath(FrostClient.MOD_ID, "frost_hud"),
                (graphics, deltaTracker) -> {
                    var mc = net.minecraft.client.Minecraft.getInstance();
                    if (mc.player == null || mc.options.hideGui) return;

                    graphics.pose().pushPose();
                    graphics.pose().scale(scale, scale, 1.0f);
                    int sw = (int) (mc.getWindow().getGuiScaledWidth() / scale);
                    int sh = (int) (mc.getWindow().getGuiScaledHeight() / scale);

                    if (FrostModules.WATERMARK.enabled()) {
                        FrostRenderer.panel(graphics, 14, 12, 142, 31);
                        FrostRenderer.text(graphics, "FROST", 24, 20, FrostRenderer.TEXT);
                        FrostRenderer.text(graphics, "WINTER CLIENT", 77, 22, FrostRenderer.MUTED);
                        FrostRenderer.accentLine(graphics, 14, 42, 142);
                    }

                    if (FrostModules.ACTIVE_LIST.enabled()) {
                        int y = 14;
                        for (var module : FrostModules.all()) {
                            if (!module.enabled() || module.category().equals("HUD")) continue;
                            String label = module.name().toUpperCase();
                            int width = mc.font.width(label) + 16;
                            int x = sw - width - 14;
                            FrostRenderer.panel(graphics, x, y, width, 19);
                            FrostRenderer.text(graphics, label, x + 8, y + 6, FrostRenderer.TEXT);
                            y += 22;
                        }
                    }

                    if (FrostModules.CENTER_TAG.enabled()) {
                        int x = sw / 2 - 72;
                        int y = sh / 2 + 28;
                        FrostRenderer.panel(graphics, x, y, 144, 38);
                        FrostRenderer.text(graphics, "◆", x + 10, y + 12, FrostRenderer.ACCENT);
                        FrostRenderer.text(graphics, "FROST", x + 31, y + 7, FrostRenderer.TEXT);
                        FrostRenderer.text(graphics, "CLIENT", x + 32, y + 21, FrostRenderer.MUTED);
                    }

                    if (FrostModules.COORDINATES.enabled()) {
                        var p = mc.player;
                        String coords = String.format(java.util.Locale.ROOT, "XYZ  %.1f  %.1f  %.1f", p.getX(), p.getY(), p.getZ());
                        FrostRenderer.panel(graphics, 14, sh - 37, mc.font.width(coords) + 16, 24);
                        FrostRenderer.text(graphics, coords, 22, sh - 29, FrostRenderer.TEXT);
                    }
                    if (FrostModules.FPS.enabled()) {
                        String fps = "FPS  " + mc.getFps();
                        int w = mc.font.width(fps) + 16;
                        FrostRenderer.panel(graphics, sw - w - 14, sh - 37, w, 24);
                        FrostRenderer.text(graphics, fps, sw - w - 6, sh - 29, FrostRenderer.TEXT);
                    }
                    if (FrostModules.CLOCK.enabled()) {
                        String clock = "TIME  " + LocalTime.now().format(CLOCK_FORMAT);
                        int w = mc.font.width(clock) + 16;
                        FrostRenderer.panel(graphics, 14, sh - 67, w, 24);
                        FrostRenderer.text(graphics, clock, 22, sh - 59, FrostRenderer.TEXT);
                    }
                    if (FrostModules.CLIENT_INFO.enabled()) {
                        String info = "FROST  1.21.11";
                        int w = mc.font.width(info) + 16;
                        FrostRenderer.panel(graphics, sw - w - 14, 39, w, 22);
                        FrostRenderer.text(graphics, info, sw - w - 6, 46, FrostRenderer.MUTED);
                    }
                    FrostVisuals.render(graphics, sw, sh);
                    graphics.pose().popPose();
                });
    }
}
