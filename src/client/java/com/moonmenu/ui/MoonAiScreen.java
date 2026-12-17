package com.moonmenu.ui;

import com.moonmenu.ai.AiConfig;
import com.moonmenu.ai.ChatStore;
import com.moonmenu.ai.ResponsesApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class MoonAiScreen extends Screen {
    private static final int SIDEBAR = 166;
    private final List<ChatStore.Conversation> conversations;
    private ChatStore.Conversation current;
    private String promptText = "";
    private boolean promptFocused = true;
    private boolean busy;
    private int scrollOffset;

    public MoonAiScreen() {
        super(Component.literal("Moon AI"));
        conversations = ChatStore.load();
        if (conversations.isEmpty()) current = ChatStore.create(conversations);
        else current = conversations.get(conversations.size() - 1);
    }

    private void newChat() {
        current = ChatStore.create(conversations);
        promptText = "";
        promptFocused = true;
        scrollOffset = 0;
    }

    private void send() {
        if (busy || promptText.isBlank() || current == null) return;
        String text = promptText.trim();
        AiConfig config = AiConfig.load();
        if (config.resolvedApiKey().isBlank()) {
            Minecraft.getInstance().gui.setScreen(new MoonAiSettingsScreen(this));
            return;
        }

        ChatStore.add(conversations, current, "user", text);
        ChatStore.ChatMessage assistant = new ChatStore.ChatMessage("assistant", "");
        current.messages.add(assistant);
        ChatStore.saveChanges(conversations, current);
        promptText = "";
        promptFocused = true;
        busy = true;
        scrollOffset = 0;

        ChatStore.Conversation targetConversation = current;
        List<ChatStore.ChatMessage> requestHistory =
                new ArrayList<>(targetConversation.messages.subList(0, targetConversation.messages.size() - 1));

        ResponsesApi.send(config, requestHistory,
                delta -> Minecraft.getInstance().execute(() -> {
                    assistant.text += delta;
                    ChatStore.saveChanges(conversations, targetConversation);
                    scrollOffset = 0;
                }),
                () -> Minecraft.getInstance().execute(() -> {
                    busy = false;
                    ChatStore.saveChanges(conversations, targetConversation);
                }),
                error -> Minecraft.getInstance().execute(() -> {
                    assistant.text += (assistant.text.isBlank() ? "" : "\\n\\n") + "Error: " + error;
                    busy = false;
                    ChatStore.saveChanges(conversations, targetConversation);
                }));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xF5090C13);
        g.fill(0, 0, SIDEBAR, height, 0xFF10141D);
        g.fill(SIDEBAR - 1, 0, SIDEBAR, height, 0xFF293143);
        g.fill(SIDEBAR, 0, width, 53, 0xEE111621);
        g.fill(SIDEBAR, 52, width, 53, 0xFF252C3B);

        g.text(font, "MOON", 18, 18, 0xFFF0F2FA, false);
        g.text(font, "AI", 61, 18, 0xFFAA9EFF, false);
        g.text(font, "YOUR IN-GAME AI", 18, 38, 0xFF8490A6, false);
        g.text(font, "CONVERSATIONS", 18, 96, 0xFF8390A6, false);

        drawButton(g, width - 111, 14, 91, 26, "SETTINGS", mouseX, mouseY);
        g.text(font, current == null ? "New conversation" : trimToWidth(current.title, width - SIDEBAR - 175),
                SIDEBAR + 22, 17, 0xFFE9EDF7, false);
        g.text(font, busy ? "GENERATING…" : "CONNECTED VIA OPENAI API",
                SIDEBAR + 22, 34, busy ? 0xFFFFCE8A : 0xFF8D9AB0, false);

        drawButton(g, 15, 58, SIDEBAR - 30, 27, "+  NEW CHAT", mouseX, mouseY);
        int historyY = 98;
        int firstHistory = Math.max(0, conversations.size() - 12);
        for (int i = firstHistory; i < conversations.size(); i++) {
            ChatStore.Conversation item = conversations.get(i);
            if (item == current) {
                rounded(g, 10, historyY - 4, SIDEBAR - 20, 27, 6, 0xFF242A3A);
                g.fill(10, historyY, 12, historyY + 18, 0xFFAA9EFF);
            }
            g.text(font, trimToWidth(item.title, SIDEBAR - 42), 19, historyY + 4,
                    item == current ? 0xFFF1F2F8 : 0xFF9BA5B7, false);
            historyY += 31;
        }

        int chatTop = 70;
        int chatBottom = height - 91;
        int chatWidth = Math.max(180, width - SIDEBAR - 48);
        List<List<String>> wrapped = new ArrayList<>();
        int totalHeight = 0;
        if (current != null) {
            for (ChatStore.ChatMessage message : current.messages) {
                List<String> lines = wrap(message.text == null ? "" : message.text, chatWidth - 30);
                wrapped.add(lines);
                totalHeight += Math.max(36, lines.size() * 10 + 25) + 10;
            }
        }

        int viewportHeight = Math.max(45, chatBottom - chatTop);
        int maxScroll = Math.max(0, totalHeight - viewportHeight);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        int y = chatBottom - totalHeight + scrollOffset;

        if (current != null && current.messages.isEmpty()) {
            int center = (chatTop + chatBottom) / 2;
            g.text(font, "WHAT CAN I HELP YOU BUILD?", SIDEBAR + 22, center - 24, 0xFFDDE3EF, false);
            g.text(font, "Ask questions, explore ideas, debug code or research a topic.",
                    SIDEBAR + 22, center - 7, 0xFF8E9AAF, false);
        } else if (current != null) {
            for (int i = 0; i < current.messages.size(); i++) {
                ChatStore.ChatMessage message = current.messages.get(i);
                List<String> lines = wrapped.get(i);
                int bubbleHeight = Math.max(36, lines.size() * 10 + 25);
                int bubbleWidth = chatWidth;
                int x = message.role.equals("user") ? width - bubbleWidth - 23 : SIDEBAR + 22;
                if (y + bubbleHeight >= chatTop && y <= chatBottom) {
                    rounded(g, x, y, bubbleWidth, bubbleHeight, 9,
                            message.role.equals("user") ? 0xFF20283A : 0xFF171D29);
                    g.text(font, message.role.equals("user") ? "YOU" : "MOON AI",
                            x + 11, y + 7, message.role.equals("user") ? 0xFFB5C9EF : 0xFFB4A8FF, false);
                    int lineY = y + 20;
                    for (String line : lines) {
                        if (lineY >= chatTop && lineY < chatBottom) {
                            g.text(font, line, x + 11, lineY, 0xFFE0E5EF, false);
                        }
                        lineY += 10;
                    }
                    if (message.role.equals("assistant") && message.text != null && message.text.isEmpty()) {
                        g.text(font, busy ? "Thinking..." : " ", x + 11, y + 21, 0xFF939DB0, false);
                    }
                }
                y += bubbleHeight + 10;
            }
        }

        rounded(g, SIDEBAR + 15, height - 82, width - SIDEBAR - 30, 48, 9, 0xFF181E2A);
        if (promptText.isEmpty()) {
            g.text(font, "Message Moon AI…", SIDEBAR + 27, height - 65,
                    promptFocused ? 0xFF9C9FB7 : 0xFF687386, false);
        } else {
            List<String> promptLines = wrap(promptText, width - SIDEBAR - 65);
            int lineStart = Math.max(0, promptLines.size() - 2);
            int lineY = height - 68;
            for (int i = lineStart; i < promptLines.size(); i++) {
                g.text(font, trimToWidth(promptLines.get(i), width - SIDEBAR - 65),
                        SIDEBAR + 27, lineY, 0xFFE9EDF7, false);
                lineY += 10;
            }
        }
        drawButton(g, width - 83, height - 73, 58, 30, busy ? "…" : "SEND", mouseX, mouseY);
        g.text(font, "ENTER TO SEND  •  SHIFT+ENTER FOR A NEW LINE",
                SIDEBAR + 19, height - 23, 0xFF667286, false);

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h,
                            String text, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        rounded(g, x, y, w, h, 6, hover ? 0xFF8276D2 : 0xFF665DB0);
        int textX = x + Math.max(5, (w - font.width(text)) / 2);
        g.text(font, text, textX, y + (h - 8) / 2, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() != 0) return super.mouseClicked(event, doubled);
        double x = event.x(), y = event.y();

        if (inside(x, y, width - 111, 14, 91, 26)) {
            Minecraft.getInstance().gui.setScreen(new MoonAiSettingsScreen(this));
            return true;
        }
        if (inside(x, y, 15, 58, SIDEBAR - 30, 27)) {
            newChat();
            return true;
        }
        if (x < SIDEBAR && y >= 94 && y < height - 90) {
            int index = Math.max(0, conversations.size() - 12) + (int) ((y - 94) / 31);
            if (index >= 0 && index < conversations.size()) {
                current = conversations.get(index);
                scrollOffset = 0;
                return true;
            }
        }
        if (inside(x, y, width - 83, height - 73, 58, 30)) {
            send();
            return true;
        }
        promptFocused = y >= height - 86 && x >= SIDEBAR;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        boolean control = (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean shift = (event.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (!promptFocused) return super.keyPressed(event);
        if (control && key == GLFW.GLFW_KEY_A) return true;
        if (control && key == GLFW.GLFW_KEY_V) {
            String clip = SelectionManager.getClipboardContents(Minecraft.getInstance());
            if (clip != null && !clip.isEmpty() && promptText.length() < 6000) {
                promptText += clip.substring(0, Math.min(clip.length(), 6000 - promptText.length()));
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !promptText.isEmpty()) {
            int end = promptText.offsetByCodePoints(promptText.length(), -1);
            promptText = promptText.substring(0, end);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (shift) promptText += "\\n";
            else send();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (promptFocused && event.isAllowedChatCharacter() && promptText.length() < 6000) {
            promptText += event.codepointAsString();
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX > SIDEBAR) {
            scrollOffset += (int) Math.round(-verticalAmount * 36);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            result.add(" ");
            return result;
        }
        for (String paragraph : text.replace("\\r", "").split("\\n", -1)) {
            if (paragraph.isEmpty()) {
                result.add(" ");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && font.width(candidate) > maxWidth) {
                    result.add(line.toString());
                    line.setLength(0);
                }
                if (font.width(word) > maxWidth) {
                    StringBuilder part = new StringBuilder();
                    for (char c : word.toCharArray()) {
                        if (!part.isEmpty() && font.width(part.toString() + c) > maxWidth) {
                            result.add(part.toString());
                            part.setLength(0);
                        }
                        part.append(c);
                    }
                    line.append(part);
                } else {
                    if (!line.isEmpty()) line.append(' ');
                    line.append(word);
                }
            }
            if (!line.isEmpty()) result.add(line.toString());
        }
        return result;
    }

    private String trimToWidth(String value, int maxWidth) {
        String text = value == null ? "New conversation" : value;
        while (!text.isEmpty() && font.width(text + "…") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text.length() < (value == null ? 0 : value.length()) ? text + "…" : text;
    }

    private static boolean inside(double x, double y, int rx, int ry, int rw, int rh) {
        return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
    }

    private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) {
                int d = r - row;
                inset = r - (int) Math.sqrt(Math.max(0, r * r - d * d));
            } else if (row >= h - r) {
                int d = row - (h - r - 1);
                inset = r - (int) Math.sqrt(Math.max(0, r * r - d * d));
            }
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
