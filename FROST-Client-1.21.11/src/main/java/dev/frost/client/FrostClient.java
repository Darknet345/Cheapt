package dev.frost.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class FrostClient implements ClientModInitializer {
    public static final String MOD_ID = "frost";
    private static KeyMapping clickGuiKey;

    @Override
    public void onInitializeClient() {
        FrostModules.init();
        FrostHud.register();
        // Right Ctrl opens the bind/module configuration screen.
        clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.frost.clickgui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FrostHotkeys.tick(client);
            FrostModules.tick(client);
            while (clickGuiKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new FrostClickGui());
                else if (client.screen instanceof FrostClickGui) client.setScreen(null);
            }
        });
    }
}
