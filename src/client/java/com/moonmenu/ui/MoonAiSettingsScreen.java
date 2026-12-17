package com.moonmenu.ui;

import com.moonmenu.ai.AiConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class MoonAiSettingsScreen extends Screen {
    private final Screen parent;
    private String apiKey = "";
    private String model = "gpt-6.3-astra";
    private boolean webSearch = true;
    private boolean keyFocused = true;
    private boolean modelFocused;
    private boolean revealKey;
    private String notice = "";

    public MoonAiSettingsScreen(Screen parent) {
        super(Component.literal("Moon AI Settings"));
        this.parent = parent;
        AiConfig config = AiConfig.load();
        apiKey = config.apiKey;
        model = config.model;
        webSearch = config.webSearch;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xF5090C13);
        int panelWidth = Math.min(540, width - 36);
        int left = (width - panelWidth) / 2;
        int top = Math.max(40, (height - 390) / 2);
        rounded(g, left, top, panelWidth, 390, 13, 0xFF171D29);
        g.text(font, "MOON AI SETTINGS", left + 22, top + 21, 0xFFF0F2FA, false);
        g.text(font, "Choose the model that powers your in-game assistant.", left + 22, top + 42,
                0xFF9BA6B8, false);

        g.text(font, "OPENAI API KEY", left + 22, top + 79, 0xFFD7DDEC, false);
        drawField(g, left + 22, top + 94, panelWidth - 44, 28, keyFocused);
        String shownKey = revealKey ? apiKey : "•".repeat(apiKey.length());
        g.text(font, trimToWidth(shownKey, panelWidth - 125), left + 31, top + 104, 0xFFE5E9F2, false);
        drawButton(g, left + panelWidth - 83, top + 96, 58, 24, revealKey ? "HIDE" : "SHOW", mouseX, mouseY);
        g.text(font, "Keys are stored locally in .minecraft/config/moon-ai.json.", left + 22, top + 130,
                0xFF8794AA, false);

        g.text(font, "MODEL ID", left + 22, top + 166, 0xFFD7DDEC, false);
        drawField(g, left + 22, top + 181, panelWidth - 44, 28, modelFocused);
        g.text(font, trimToWidth(model, panelWidth - 65), left + 31, top + 191, 0xFFE5E9F2, false);
        g.text(font, "Default: gpt-6.3-astra • Use a model available to your API account.",
                left + 22, top + 217, 0xFF8794AA, false);

        drawButton(g, left + 22, top + 250, panelWidth - 44, 27,
                "WEB SEARCH: " + (webSearch ? "ON" : "OFF"), mouseX, mouseY);
        g.text(font, "Web search may add separate provider charges.", left + 22, top + 286,
                0xFF8794AA, false);
        g.text(font, "Never share your API key or the config file containing it.",
                left + 22, top + 307, 0xFFFFC98A, false);
        g.text(font, "API access and billing are separate from ChatGPT.", left + 22, top + 322,
                0xFFFFC98A, false);

        drawButton(g, left + 22, top + 348, 85, 25, "BACK", mouseX, mouseY);
        drawButton(g, left + panelWidth - 166, top + 348, 144, 25, "SAVE SETTINGS", mouseX, mouseY);
        if (!notice.isBlank()) g.text(font, notice, left + 118, top + 356, 0xFF9DE0B5, false);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void save() {
        AiConfig config = AiConfig.load();
        config.apiKey = apiKey.trim();
        config.model = model.trim().isEmpty() ? "gpt-6.3-astra" : model.trim();
        config.webSearch = webSearch;
        config.reasoningEffort = "high";
        config.save();
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() != 0) return super.mouseClicked(event, doubled);
        double x = event.x(), y = event.y();
        int panelWidth = Math.min(540, width - 36);
        int left = (width - panelWidth) / 2;
        int top = Math.max(40, (height - 390) / 2);

        if (inside(x, y, left + 22, top + 94, panelWidth - 112, 28)) {
            keyFocused = true;
            modelFocused = false;
        } else if (inside(x, y, left + panelWidth - 83, top + 96, 58, 24)) {
            revealKey = !revealKey;
            keyFocused = true;
            modelFocused = false;
        } else if (inside(x, y, left + 22, top + 181, panelWidth - 44, 28)) {
            keyFocused = false;
            modelFocused = true;
        } else if (inside(x, y, left + 22, top + 250, panelWidth - 44, 27)) {
            webSearch = !webSearch;
            keyFocused = false;
            modelFocused = false;
        } else if (inside(x, y, left + 22, top + 348, 85, 25)) {
            Minecraft.getInstance().gui.setScreen(parent);
        } else if (inside(x, y, left + panelWidth - 166, top + 348, 144, 25)) {
            save();
        } else {
            keyFocused = false;
            modelFocused = false;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        boolean control = (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().gui.setScreen(parent);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        String value = keyFocused ? apiKey : model;
        if (control && key == GLFW.GLFW_KEY_V) {
            String clip = SelectionManager.getClipboardContents(Minecraft.getInstance());
            if (clip != null) value = value + clip;
        } else if (control && key == GLFW.GLFW_KEY_A) {
            value = "";
        } else if (key == GLFW.GLFW_KEY_BACKSPACE && !value.isEmpty()) {
            int end = value.offsetByCodePoints(value.length(), -1);
            value = value.substring(0, end);
        } else {
            return super.keyPressed(event);
        }
        if (keyFocused) apiKey = value.substring(0, Math.min(value.length(), 400));
        else if (modelFocused) model = value.substring(0, Math.min(value.length(), 120));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter()) return super.charTyped(event);
        String value = keyFocused ? apiKey : model;
        int limit = keyFocused ? 400 : 120;
        if (keyFocused || modelFocused) {
            value += event.codepointAsString();
            value = value.substring(0, Math.min(value.length(), limit));
            if (keyFocused) apiKey = value;
            else model = value;
            return true;
        }
        return super.charTyped(event);
    }

    private void drawField(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean focused) {
        rounded(g, x, y, w, h, 6, focused ? 0xFF20263A : 0xFF0E131D);
        g.fill(x, y, x + w, y + 1, focused ? 0xFF9C8EFF : 0xFF343D4D);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h,
                            String text, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        rounded(g, x, y, w, h, 6, hover ? 0xFF8276D2 : 0xFF665DB0);
        g.text(font, text, x + Math.max(5, (w - font.width(text)) / 2),
                y + (h - 8) / 2, 0xFFFFFFFF, false);
    }

    private String trimToWidth(String value, int maxWidth) {
        String text = value == null ? "" : value;
        while (!text.isEmpty() && font.width(text + "…") > maxWidth) text = text.substring(0, text.length() - 1);
        return text.length() < (value == null ? 0 : value.length()) ? text + "…" : text;
    }

    private static boolean inside(double x, double y, int rx, int ry, int rw, int rh) {
        return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
    }

    private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        int radius = Math.max(0, Math.min(r, Math.min(w / 2, h / 2)));
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < radius) {
                int d = radius - row;
                inset = radius - (int) Math.sqrt(Math.max(0, radius * radius - d * d));
            } else if (row >= h - radius) {
                int d = row - (h - radius - 1);
                inset = radius - (int) Math.sqrt(Math.max(0, radius * radius - d * d));
            }
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
