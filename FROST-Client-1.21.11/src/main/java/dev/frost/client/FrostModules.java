package dev.frost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.IdentityHashMap;
import java.util.Map;

/** Central registry and tick logic for FROST modules. */
public final class FrostModules {
    public static final String[] CATEGORIES = {"VISUALS", "HUD", "PLAYER", "MOVEMENT", "RENDER", "MISC", "COMBAT", "HOTKEYS"};
    private static final List<Module> ALL = new ArrayList<>();
    private static final Set<Integer> DOWN_KEYS = new HashSet<>();

    public static final Module KILL_AURA = add("Kill Aura", "COMBAT", false, GLFW.GLFW_KEY_UNKNOWN);

    public static final Module CUSTOM_CROSSHAIR = add("Custom Crosshair", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module ARMOR_HUD = add("Armor HUD", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module TARGET_HUD = add("Target HUD", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module NO_BOBBING = add("No Bobbing", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module KEYSTROKES = add("Keystrokes", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module PLAYER_GLOW = add("Player Glow", "VISUALS", false, GLFW.GLFW_KEY_UNKNOWN);

    public static final Module WATERMARK = add("Watermark", "HUD", true, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module ACTIVE_LIST = add("Active List", "HUD", true, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module CENTER_TAG = add("Center Tag", "HUD", true, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module COORDINATES = add("Coordinates", "HUD", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module FPS = add("FPS", "HUD", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module CLOCK = add("Clock", "HUD", false, GLFW.GLFW_KEY_UNKNOWN);

    public static final Module TOGGLE_SPRINT = add("Toggle Sprint", "MOVEMENT", false, GLFW.GLFW_KEY_G);
    public static final Module AUTO_JUMP = add("Auto Jump", "MOVEMENT", false, GLFW.GLFW_KEY_B);

    public static final Module FULLBRIGHT = add("Fullbright", "RENDER", false, GLFW.GLFW_KEY_J);

    public static final Module AUTO_RESPAWN = add("Auto Respawn", "PLAYER", false, GLFW.GLFW_KEY_UNKNOWN);
    public static final Module CLIENT_INFO = add("Client Info", "MISC", false, GLFW.GLFW_KEY_UNKNOWN);

    private static boolean fullbrightWasActive;
    private static boolean noBobbingWasActive;
    private static boolean previousBobView = true;
    private static final Map<Player, Boolean> GLOW_STATES = new IdentityHashMap<>();
    private static double previousGamma = 0.5;
    private static int jumpCooldown;
    private static final double KILL_AURA_RANGE = 3.2D;

    private FrostModules() {}

    private static Module add(String name, String category, boolean enabled, int keyCode) {
        Module module = new Module(name, category, enabled, keyCode);
        ALL.add(module);
        return module;
    }

    public static void init() {
        FrostConfig.load();
    }

    public static List<Module> all() {
        return List.copyOf(ALL);
    }

    public static boolean isKeyDown(int key) {
        return DOWN_KEYS.contains(key);
    }

    /** Event-driven key state; works with Pojav's emulated/touch keyboard events. */
    public static void onKeyEvent(int key, int action) {
        if (action == GLFW.GLFW_RELEASE) DOWN_KEYS.remove(key);
        else DOWN_KEYS.add(key);
    }

    /** Called once per client tick. */
    public static void tick(Minecraft client) {
        if (client == null) return;

        for (Module module : ALL) {
            if (module.keyCode() == GLFW.GLFW_KEY_UNKNOWN || client.screen != null) {
                module.updateKeyState(false);
                continue;
            }
            boolean down = DOWN_KEYS.contains(module.keyCode());
            if (down && !module.wasDown()) module.toggle();
            module.updateKeyState(down);
        }

        if (client.player == null) {
            restoreGamma(client);
            restoreBobView(client);
            restorePlayerGlow();
            return;
        }

        if (NO_BOBBING.enabled()) {
            if (!noBobbingWasActive) previousBobView = client.options.bobView().get();
            client.options.bobView().set(false);
            noBobbingWasActive = true;
        } else {
            restoreBobView(client);
        }

        if (PLAYER_GLOW.enabled() && client.level != null) {
            for (Player other : client.level.getEntitiesOfClass(Player.class,
                    client.player.getBoundingBox().inflate(64.0),
                    candidate -> candidate != client.player && candidate.isAlive())) {
                GLOW_STATES.putIfAbsent(other, other.isCurrentlyGlowing());
                other.setGlowingTag(true);
            }
        } else {
            restorePlayerGlow();
        }

        // Kill Aura: nearest visible player only; attacks respect the vanilla attack cooldown.
        // It is disabled by default and does not target mobs, armor stands, or spectators.
        if (KILL_AURA.enabled() && client.screen == null && client.level != null && client.gameMode != null) {
            Player self = client.player;
            Player target = client.level.getEntitiesOfClass(Player.class,
                            self.getBoundingBox().inflate(KILL_AURA_RANGE),
                            candidate -> candidate != self && candidate.isAlive() && !candidate.isSpectator()
                                    && self.distanceTo(candidate) <= KILL_AURA_RANGE
                                    && self.hasLineOfSight(candidate))
                    .stream()
                    .min(java.util.Comparator.comparingDouble(self::distanceTo))
                    .orElse(null);
            if (target != null) {
                self.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
                if (self.getAttackStrengthScale(0.5F) >= 1.0F) {
                    client.gameMode.attack(self, target);
                    self.swing(InteractionHand.MAIN_HAND);
                }
            }
        }

        if (TOGGLE_SPRINT.enabled() && client.player.input.hasForwardImpulse() && !client.player.isCrouching()) {
            client.player.setSprinting(true);
        }

        if (AUTO_JUMP.enabled()) {
            if (jumpCooldown > 0) jumpCooldown--;
            if (jumpCooldown == 0 && client.player.isOnGround()
                    && client.player.input.hasForwardImpulse() && !client.player.isCrouching()) {
                client.player.jumpFromGround();
                jumpCooldown = 8;
            }
        } else {
            jumpCooldown = 0;
        }

        if (AUTO_RESPAWN.enabled() && client.player.isDeadOrDying() && client.player.deathTime > 0) {
            client.player.respawn();
        }

        if (FULLBRIGHT.enabled()) {
            if (!fullbrightWasActive) previousGamma = client.options.gamma().get();
            client.options.gamma().set(1.0);
            fullbrightWasActive = true;
        } else {
            restoreGamma(client);
        }
    }

    private static void restorePlayerGlow() {
        for (Map.Entry<Player, Boolean> entry : GLOW_STATES.entrySet()) {
            entry.getKey().setGlowingTag(entry.getValue());
        }
        GLOW_STATES.clear();
    }

    private static void restoreBobView(Minecraft client) {
        if (noBobbingWasActive) {
            client.options.bobView().set(previousBobView);
            noBobbingWasActive = false;
        }
    }

    private static void restoreGamma(Minecraft client) {
        if (fullbrightWasActive) {
            client.options.gamma().set(previousGamma);
            fullbrightWasActive = false;
        }
    }

    public static final class Module {
        private final String name;
        private final String category;
        private boolean enabled;
        private boolean wasDown;
        private int keyCode;

        Module(String name, String category, boolean enabled, int keyCode) {
            this.name = name;
            this.category = category;
            this.enabled = enabled;
            this.keyCode = keyCode;
        }

        public String name() { return name; }
        public String category() { return category; }
        public boolean enabled() { return enabled; }
        public int keyCode() { return keyCode; }
        public boolean wasDown() { return wasDown; }
        void updateKeyState(boolean value) { wasDown = value; }
        void setKeyCodeWithoutSave(int value) { keyCode = value; }
        public void setKeyCode(int value) { keyCode = value; FrostConfig.save(); }
        void setEnabledWithoutSave(boolean value) { enabled = value; }
        public void toggle() { setEnabled(!enabled); }
        public void setEnabled(boolean value) {
            if (enabled != value) {
                enabled = value;
                FrostConfig.save();
            }
        }
    }
}
