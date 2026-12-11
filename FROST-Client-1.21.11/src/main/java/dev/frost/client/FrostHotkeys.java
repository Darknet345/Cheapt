package dev.frost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import org.lwjgl.glfw.GLFW;

import java.util.function.Predicate;

/**
 * FROST PvP inventory shortcuts.
 *
 * Number keys move the requested item into the corresponding hotbar slot (if
 * it is in the main inventory) and select it. Q/C share the mace action.
 * F performs an Elytra Swap. F3+F4 drops one item from the selected stack.
 */
public final class FrostHotkeys {
    private static final int[] KEYS = {
            GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4,
            GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_C,
            GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT,
            GLFW.GLFW_KEY_F3, GLFW.GLFW_KEY_F4
    };
    private static final boolean[] KEY_DOWN = new boolean[KEYS.length];
    private static final boolean[] WAS_DOWN = new boolean[KEYS.length];

    private FrostHotkeys() {}

    /** Receives physical/touch-emulated key events from Minecraft's input callback. */
    public static void onKeyEvent(int key, int action) {
        boolean down = action != GLFW.GLFW_RELEASE;
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i] == key) KEY_DOWN[i] = down;
        }
    }

    public static boolean isDown(int key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i] == key) return KEY_DOWN[i];
        }
        return false;
    }

    public static void tick(Minecraft client) {
        if (client == null) return;
        boolean[] down = KEY_DOWN.clone();
        boolean altDown = down[8] || down[9];
        boolean f3f4Down = down[10] && down[11];

        // Do not trigger inventory actions while typing in chat or using a GUI.
        if (client.player == null || client.gameMode == null || client.screen != null) {
            System.arraycopy(down, 0, WAS_DOWN, 0, KEYS.length);
            return;
        }

        if (pressed(down, 0)) selectItem(client, 0, FrostHotkeys::isSword, "меч");
        if (pressed(down, 1)) selectItem(client, 1, stack -> isItem(stack, "firework_rocket"), "фейерверк");
        if (pressed(down, 2)) selectItem(client, 2, stack -> isItem(stack, "ender_pearl"), "эндер-жемчуг");
        if (pressed(down, 3)) selectItem(client, 3, stack -> isItem(stack, "golden_apple"), "золотое яблоко");
        if (pressed(down, 4) || pressed(down, 7)) selectItem(client, 4, stack -> isItem(stack, "mace"), "булава");
        if (pressed(down, 5)) selectItem(client, 5, FrostHotkeys::isSpear, "копьё");
        if (pressed(down, 6)) elytraSwap(client);
        if (altDown && !(WAS_DOWN[8] || WAS_DOWN[9])) {
            selectItem(client, 6, stack -> isItem(stack, "wind_charge"), "заряд ветра");
        }
        if (f3f4Down && !(WAS_DOWN[10] && WAS_DOWN[11])) dropSelectedStack(client);

        System.arraycopy(down, 0, WAS_DOWN, 0, KEYS.length);
    }

    private static boolean pressed(boolean[] down, int index) {
        return down[index] && !WAS_DOWN[index];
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
            client.gameMode.handleInventoryMouseClick(
                    player.containerMenu.containerId,
                    menuSlot,
                    targetHotbarSlot,
                    ClickType.SWAP,
                    player
            );
        }
        player.getInventory().setSelectedSlot(targetHotbarSlot);
    }

    private static int findInventoryItem(Player player, Predicate<ItemStack> matcher) {
        // Prefer the requested hotbar destination, then the rest of the hotbar,
        // then the main inventory. This avoids unnecessary swaps when possible.
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && matcher.test(stack)) return i;
        }
        return -1;
    }

    private static boolean isSword(ItemStack stack) {
        return itemPath(stack).endsWith("_sword");
    }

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
                ? FrostHotkeys::isChestplate
                : stack -> isItem(stack, "elytra"));

        if (inventoryIndex < 0) {
            player.displayClientMessage(Component.literal(wearingElytra
                    ? "FROST: нагрудник не найден в инвентаре"
                    : "FROST: элитра не найдена в инвентаре"), true);
            return;
        }

        int sourceSlot = inventoryIndex < 9 ? 37 + inventoryIndex : inventoryIndex + 1;
        int menuId = player.containerMenu.containerId;
        // Player inventory menu: chest armor is slot 6. Three pickup clicks
        // exchange the equipped chest item with the selected inventory item.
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
