package dev.frost.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents vanilla Q/F/F3+F4 actions from colliding with FROST PvP shortcuts. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void frost$filterShortcutConflicts(long window, int action, KeyEvent input, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        int key = input.key();
        FrostHotkeys.onKeyEvent(key, action);
        FrostModules.onKeyEvent(key, action);
        if (client.player == null || client.screen != null || action == GLFW.GLFW_RELEASE) return;
        // Suppress vanilla drop/offhand actions only while those keys are assigned to FROST.
        if ((key == GLFW.GLFW_KEY_Q || key == GLFW.GLFW_KEY_F) && FrostHotkeys.isBound(key)) {
            ci.cancel();
            return;
        }

        // F3+F4 is reserved for FROST's drop-one-item shortcut.
        if (key == GLFW.GLFW_KEY_F4 && FrostHotkeys.isDown(GLFW.GLFW_KEY_F3)) {
            ci.cancel();
        }
    }
}
