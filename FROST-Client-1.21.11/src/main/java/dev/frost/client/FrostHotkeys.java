package dev.frost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Configurable FROST PvP inventory shortcuts. */
public final class FrostHotkeys {
    public static final String[] ACTION_IDS = {
            "sword", "firework", "ender_pearl", "golden_apple", "mace_q",
            "spear", "elytra_swap", "mace_c", "wind_charge"
    };
    public static final String[] ACTION_LABELS = {
            "Меч", "Фейерверк", "Эндер-жемчуг", "Золотое яблоко", "Булава (Q)",
            "Копьё", "Elytra Swap", "Булава (C)", "Заряд ветра"
    };
    private static final int[] DEFAULT_KEYS = {
            GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4,
            GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_C,
            GLFW.GLFW_KEY_LEFT_ALT
    };
    private static final int[] BINDINGS = DEFAULT_KEYS.clone();
    private static final Set<Integer> DOWN_KEYS = new HashSet<>();
    private static final Set<Integer> WAS_DOWN = new HashSet<>();
    private static boolean f3WasDown, f4WasDown;

    private FrostHotkeys() {}

    public static int binding(int action) { return BINDINGS[action]; }

    public static void setBinding(int action, int key) {
        if (action < 0 || action >= BINDINGS.length) return;
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_CONTROL
                || key == GLFW.GLFW_KEY_F3 || key == GLFW.GLFW_KEY_F4) return;
        for (int i = 0; i < BINDINGS.length; i++) {
            if (i != action && BINDINGS[i] == key) BINDINGS[i] = GLFW.GLFW_KEY_UNKNOWN;
        }
        BINDINGS[action] = key;
        DOWN_KEYS.remove(key);
        WAS_DOWN.clear();
        FrostConfig.save();
    }

    public static String keyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "NONE";
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return Character.toString((char) ('0' + key - GLFW.GLFW_KEY_0));
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return Character.toString((char) ('A' + key - GLFW.GLFW_KEY_A));
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R-ALT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L-CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R-CTRL";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L-SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R-SHIFT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_F3 -> "F3";
            case GLFW.GLFW_KEY_F4 -> "F4";
            case GLFW.GLFW_KEY_UNKNOWN -> "NONE";
            default -> "KEY " + key;
        };
    }

    public static void loadBindings(int[] values) {
        if (values == null) return;
        for (int i = 0; i < Math.min(values.length, BINDINGS.length); i++) {
            BINDINGS[i] = values[i] >= 0 ? values[i] : DEFAULT_KEYS[i];
        }
        DOWN_KEYS.clear();
        WAS_DOWN.clear();
    }

    public static int[] bindingsCopy() { return BINDINGS.clone(); }

    public static void onKeyEvent(int key, int action) {
        if (action == GLFW.GLFW_RELEASE) DOWN_KEYS.remove(key);
        else DOWN_KEYS.add(key);
    }

    public static boolean isDown(int key) { return DOWN_KEYS.contains(key); }

    public static boolean isBound(int key) {
        for (int bound : BINDINGS) if (bound == key) return true;
        return false;
    }

    public static boolean shouldCancelVanillaKey(int key) {
        if (key == GLFW.GLFW_KEY_F3 || key == GLFW.GLFW_KEY_F4) return false;
        for (int bound : BINDINGS) if (bound == key) return true;
        return false;
    }

    public static void tick(Minecraft client) {
        if (client == null) return;
        if (client.player == null || client.gameMode == null || client.screen != null) {
            WAS_DOWN.clear();
            WAS_DOWN.addAll(DOWN_KEYS);
            f3WasDown = DOWN_KEYS.contains(GLFW.GLFW_KEY_F3);
            f4WasDown = DOWN_KEYS.contains(GLFW.GLFW_KEY_F4);
            return;
        }

        for (int i = 0; i < BINDINGS.length; i++) {
            int key = BINDINGS[i];
            if (key == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = i == 8
                    ? DOWN_KEYS.contains(GLFW.GLFW_KEY_LEFT_ALT) || DOWN_KEYS.contains(GLFW.GLFW_KEY_RIGHT_ALT)
                    : DOWN_KEYS.contains(key);
            boolean wasDown = i == 8
                    ? WAS_DOWN.contains(GLFW.GLFW_KEY_LEFT_ALT) || WAS_DOWN.contains(GLFW.GLFW_KEY_RIGHT_ALT)
                    : WAS_DOWN.contains(key);
            if (down && !wasDown) runAction(client, i);
        }

        boolean f3 = DOWN_KEYS.contains(GLFW.GLFW_KEY_F3);
        boolean f4 = DOWN_KEYS.contains(GLFW.GLFW_KEY_F4);
        if (f3 && f4 && !(f3WasDown && f4WasDown)) dropSelectedStack(client);
        f3WasDown = f3;
        f4WasDown = f4;
        WAS_DOWN.clear();
        WAS_DOWN.addAll(DOWN_KEYS);
    }

    private static void runAction(Minecraft client, int action) {
        switch (action) {
            case 0 -> selectItem(client, 0, FrostHotkeys::isSword, "меч");
            case 1 -> selectItem(client, 1, stack -> isItem(stack, "firework_rocket"), "фейерверк");
            case 2 -> selectItem(client, 2, stack -> isItem(stack, "ender_pearl"), "эндер-жемчуг");
            case 3 -> selectItem(client, 3, stack -> isItem(stack, "golden_apple"), "золотое яблоко");
            case 4, 7 -> selectItem(client, 4, stack -> isItem(stack, "mace"), "булава");
            case 5 -> selectItem(client, 5, FrostHotkeys::isSpear, "копьё");
            case 6 -> elytraSwap(client);
            case 8 -> selectItem(client, 6, stack -> isItem(stack, "wind_charge"), "заряд ветра");
            default -> { }
        }
    }

    private static void selectItem(Minecraft client, int targetHotbarSlot,
                                   Predicate<ItemStack> matcher, String itemName) {
        Player player = client.player;
        int inventoryIndex = findInventoryItem(player, matcher);
        if (inventoryIndex < 0) {
            player.displayClientMessage(Component.literal("FROST: " + itemName + " не найден(а) в инвентаре"), true);
            return;
        }
        if (inventoryIndex != targetHotbarSlot) {
            int menuSlot = inventoryIndex < 9 ? 37 + inventoryIndex : inventoryIndex + 1;
            client.gameMode.handleInventoryMouseClick(player.containerMenu.containerId,
                    menuSlot, targetHotbarSlot, ClickType.SWAP, player);
        }
        player.getInventory().setSelectedSlot(targetHotbarSlot);
    }

    private static int findInventoryItem(Player player, Predicate<ItemStack> matcher) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && matcher.test(stack)) return i;
        }
        return -1;
    }

    private static boolean isSword(ItemStack stack) { return itemPath(stack).endsWith("_sword"); }
    private static boolean isSpear(ItemStack stack) {
        String path = itemPath(stack);
        return path.equals("spear") || path.endsWith("_spear");
    }
    private static boolean isItem(ItemStack stack, String path) {
        return !stack.isEmpty() && itemPath(stack).equals(path);
    }
    private static String itemPath(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static void elytraSwap(Minecraft client) {
        Player player = client.player;
        ItemStack equipped = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean wearingElytra = isItem(equipped, "elytra");
        int inventoryIndex = findInventoryItem(player, wearingElytra
                ? FrostHotkeys::isChestplate : stack -> isItem(stack, "elytra"));
        if (inventoryIndex < 0) {
            player.displayClientMessage(Component.literal(wearingElytra
                    ? "FROST: нагрудник не найден в инвентаре"
                    : "FROST: элитра не найдена в инвентаре"), true);
            return;
        }
        int sourceSlot = inventoryIndex < 9 ? 37 + inventoryIndex : inventoryIndex + 1;
        int menuId = player.containerMenu.containerId;
        client.gameMode.handleInventoryMouseClick(menuId, sourceSlot, 0, ClickType.PICKUP, player);
        client.gameMode.handleInventoryMouseClick(menuId, 6, 0, ClickType.PICKUP, player);
        client.gameMode.handleInventoryMouseClick(menuId, sourceSlot, 0, ClickType.PICKUP, player);
        player.displayClientMessage(Component.literal(wearingElytra
                ? "FROST: Elytra Swap — нагрудник экипирован"
                : "FROST: Elytra Swap — элитра экипирована"), true);
    }

    private static boolean isChestplate(ItemStack stack) {
        return !stack.isEmpty() && itemPath(stack).endsWith("_chestplate");
    }

    private static void dropSelectedStack(Minecraft client) {
        Player player = client.player;
        if (player.getMainHandItem().isEmpty()) {
            player.displayClientMessage(Component.literal("FROST: в руке нет предмета"), true);
            return;
        }
        player.getInventory().dropSelectedItem(false);
        player.displayClientMessage(Component.literal("FROST: один предмет выброшен"), true);
    }
}
