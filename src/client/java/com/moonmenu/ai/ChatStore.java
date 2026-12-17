package com.moonmenu.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class ChatStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("moon-ai-history.json");
    private static final Type LIST_TYPE = new TypeToken<ArrayList<Conversation>>() {}.getType();

    private ChatStore() {}

    public static List<Conversation> load() {
        try {
            if (!Files.exists(FILE)) return new ArrayList<>();
            List<Conversation> loaded = GSON.fromJson(Files.readString(FILE), LIST_TYPE);
            if (loaded == null) return new ArrayList<>();
            loaded.removeIf(c -> c == null || c.id == null);
            for (Conversation conversation : loaded) {
                if (conversation.messages == null) conversation.messages = new ArrayList<>();
                if (conversation.title == null || conversation.title.isBlank()) {
                    conversation.title = "New conversation";
                }
            }
            loaded.sort(Comparator.comparingLong(c -> c.updatedAt));
            return loaded;
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public static void save(List<Conversation> conversations) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(conversations));
        } catch (IOException exception) {
            System.err.println("[Moon AI] Could not save chat history: " + exception.getMessage());
        }
    }

    public static Conversation create(List<Conversation> all) {
        Conversation conversation = new Conversation();
        conversation.id = UUID.randomUUID().toString();
        conversation.title = "New conversation";
        conversation.updatedAt = System.currentTimeMillis();
        all.add(conversation);
        while (all.size() > 30) all.remove(0);
        save(all);
        return conversation;
    }

    public static void add(List<Conversation> all, Conversation conversation, String role, String text) {
        conversation.messages.add(new ChatMessage(role, text));
        if ("user".equals(role) && "New conversation".equals(conversation.title)) {
            String clean = text.replaceAll("\\s+", " ").trim();
            conversation.title = clean.length() > 32 ? clean.substring(0, 32) + "…" : clean;
        }
        saveChanges(all, conversation);
    }

    public static void saveChanges(List<Conversation> all, Conversation conversation) {
        conversation.updatedAt = System.currentTimeMillis();
        save(all);
    }

    public static final class Conversation {
        public String id;
        public String title;
        public long updatedAt;
        public List<ChatMessage> messages = new ArrayList<>();
        public Conversation() {}
    }

    public static final class ChatMessage {
        public String role;
        public String text;
        public ChatMessage() {}
        public ChatMessage(String role, String text) {
            this.role = role;
            this.text = text;
        }
    }
}
