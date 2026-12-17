package com.moonmenu.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AiConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("moon-ai.json");

    public String apiKey = "";
    public String model = "gpt-6.3-astra";
    public boolean webSearch = true;
    public String reasoningEffort = "high";

    public static AiConfig load() {
        if (!Files.exists(FILE)) {
            AiConfig defaults = new AiConfig();
            defaults.save();
            return defaults;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            AiConfig config = new AiConfig();
            config.apiKey = string(json, "apiKey", "");
            config.model = string(json, "model", "gpt-6.3-astra");
            config.webSearch = !json.has("webSearch") || json.get("webSearch").getAsBoolean();
            config.reasoningEffort = string(json, "reasoningEffort", "high");
            if (config.model.isBlank()) config.model = "gpt-6.3-astra";
            return config;
        } catch (Exception ignored) {
            return new AiConfig();
        }
    }

    private static String string(JsonObject json, String key, String fallback) {
        return json.has(key) && !json.get(key).isJsonNull()
                ? json.get(key).getAsString() : fallback;
    }

    public String resolvedApiKey() {
        String environmentKey = System.getenv("MOON_AI_API_KEY");
        return environmentKey != null && !environmentKey.isBlank() ? environmentKey.trim() : apiKey.trim();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException exception) {
            System.err.println("[Moon AI] Could not save configuration: " + exception.getMessage());
        }
    }

    public static Path filePath() {
        return FILE;
    }
}
