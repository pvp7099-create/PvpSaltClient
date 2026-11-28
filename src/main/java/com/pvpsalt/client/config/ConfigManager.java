package com.pvpsalt.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pvpsalt.client.PvpSaltClient;
import com.pvpsalt.client.module.Module;
import com.pvpsalt.client.setting.Setting;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("pvpsaltclient.json"); }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            for (Module m : PvpSaltClient.modules.modules) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", !m.hold && m.enabled);
                o.addProperty("key", m.key);
                JsonObject s = new JsonObject();
                for (Setting st : m.settings) s.add(st.name, st.save());
                o.add("settings", s);
                root.add(m.name, o);
            }
            Files.writeString(file(), GSON.toJson(root));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) { save(); return; }
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            for (Module m : PvpSaltClient.modules.modules) {
                if (!root.has(m.name)) continue;
                JsonObject o = root.getAsJsonObject(m.name);
                if (o.has("key")) m.key = o.get("key").getAsInt();
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting st : m.settings) {
                        JsonElement e = s.get(st.name);
                        if (e != null) { try { st.load(e); } catch (Exception ignored) {} }
                    }
                }
                if (o.has("enabled") && !m.hold) m.setEnabled(o.get("enabled").getAsBoolean());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
