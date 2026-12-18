package dev.frost.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FrostConfig {
    private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath()
            .resolve("config").resolve("frost-client.json");

    private FrostConfig() {}

    public static void load() {
        if (!Files.isRegularFile(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("hudScale")) FrostHud.setScale(root.get("hudScale").getAsFloat());

            JsonElement hotkeysElement = root.get("hotkeys");
            if (hotkeysElement != null && hotkeysElement.isJsonArray()) {
                com.google.gson.JsonArray values = hotkeysElement.getAsJsonArray();
                int[] keys = new int[values.size()];
                for (int i = 0; i < values.size(); i++) keys[i] = values.get(i).getAsInt();
                FrostHotkeys.loadBindings(keys);
            }

            JsonElement modulesElement = root.get("modules");
            if (modulesElement == null || !modulesElement.isJsonObject()) return;
            JsonObject modules = modulesElement.getAsJsonObject();
            for (FrostModules.Module module : FrostModules.all()) {
                JsonElement element = modules.get(module.name());
                if (element == null || !element.isJsonObject()) continue;
                JsonObject state = element.getAsJsonObject();
                if (state.has("enabled")) module.setEnabledWithoutSave(state.get("enabled").getAsBoolean());
                if (state.has("key")) module.setKeyCodeWithoutSave(state.get("key").getAsInt());
            }
        } catch (Exception e) {
            System.err.println("[FROST] Config load failed: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("hudScale", FrostHud.scale());
            com.google.gson.JsonArray hotkeys = new com.google.gson.JsonArray();
            for (int key : FrostHotkeys.bindingsCopy()) hotkeys.add(key);
            root.add("hotkeys", hotkeys);

            JsonObject modules = new JsonObject();
            for (FrostModules.Module module : FrostModules.all()) {
                JsonObject state = new JsonObject();
                state.addProperty("enabled", module.enabled());
                state.addProperty("key", module.keyCode());
                modules.add(module.name(), state);
            }
            root.add("modules", modules);
            Files.writeString(FILE, root.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[FROST] Config save failed: " + e.getMessage());
        }
    }
}
