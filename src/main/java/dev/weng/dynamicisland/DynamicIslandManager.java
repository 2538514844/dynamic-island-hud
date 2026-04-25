package dev.weng.dynamicisland;

import dev.weng.dynamicisland.animation.AnimationUtil;
import dev.weng.dynamicisland.animation.Direction;
import dev.weng.dynamicisland.animation.impl.EaseOutExpo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import org.joml.Matrix4f;
import org.ladysnake.satin.api.managed.ManagedShaderEffect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DynamicIslandManager {
    private final DynamicIslandRenderer renderer = new DynamicIslandRenderer();
    private final ContainerPreview containerPreview = new ContainerPreview();
    private final List<IslandContent> frameContents = new ArrayList<>();
    private final List<TimedIslandContent> timedContents = new ArrayList<>();
    private final EaseOutExpo visibleAnimation = new EaseOutExpo(360, 1.0D);

    private String title = "Dynamic Island";
    private float islandY = IslandLayout.TOP_Y;
    private float textSpacing = 3.0F;
    private float paddingW = 29.0F;
    private float paddingH = 8.0F;
    private int colorR;
    private int colorG;
    private int colorB;
    private int colorA = 31;

    private boolean visible = true;
    private float renderX;
    private float width = 120.0F;
    private float height = IslandLayout.MIN_HEIGHT;
    private long lastMS = System.currentTimeMillis();

    public void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.textRenderer == null) {
            containerPreview.clear();
            return;
        }

        updateAnimationDelta();

        TextRenderer textRenderer = client.textRenderer;
        List<IslandContent> contents = collectContents(client, textRenderer);
        String defaultMeta = defaultMeta(client);
        updateBounds(client, textRenderer, defaultMeta, contents);

        float alpha = (float) visibleAnimation.getOutput();
        if (alpha <= 0.01F) {
            return;
        }

        renderer.render(context, currentState(alpha), backgroundColor(), title, defaultMeta, textSpacing, contents);
    }

    public void renderBlur(ManagedShaderEffect blurEffect, float tickDelta) {
        if (blurEffect == null || visibleAnimation.getOutput() <= 0.01D) {
            return;
        }

        renderer.renderBlur(blurEffect, currentState((float) visibleAnimation.getOutput()), tickDelta);
    }

    public void addContent(ContentType type, String title, String description, long timeMs) {
        timedContents.add(new TimedIslandContent(type, clean(title, "Notice"), clean(description, ""), Math.max(timeMs, 500L)));
    }

    public void addContent(Runnable content, int width, int height, int weight) {
        frameContents.add(new IslandContent((IslandContentRenderer) (context, x, y, islandWidth, alpha) -> content.run(), width, height, weight));
    }

    public void addContent(ContentRenderer renderer, int width, int height, int weight) {
        frameContents.add(new IslandContent(renderer::render, width, height, weight));
    }

    public void setVisible(boolean visible) {
        if (this.visible == visible) {
            return;
        }

        this.visible = visible;
        visibleAnimation.setDirection(visible ? Direction.FORWARDS : Direction.BACKWARDS);
    }

    public boolean isVisible() {
        return visible;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = clean(title, "Dynamic Island").replace("\\n", " ").replace('\n', ' ');
    }

    public float getPaddingW() {
        return paddingW;
    }

    public void setPaddingW(float paddingW) {
        this.paddingW = ShapeRenderer.clamp(paddingW, 10.0F, 120.0F);
    }

    public float getIslandY() {
        return islandY;
    }

    public void setIslandY(float islandY) {
        this.islandY = ShapeRenderer.clamp(islandY, 0.0F, 120.0F);
    }

    public float getTextSpacing() {
        return textSpacing;
    }

    public void setTextSpacing(float textSpacing) {
        this.textSpacing = ShapeRenderer.clamp(textSpacing, 0.0F, 32.0F);
    }

    public int getColorR() {
        return colorR;
    }

    public void setColorR(int colorR) {
        this.colorR = ShapeRenderer.clamp(colorR, 0, 255);
    }

    public int getColorG() {
        return colorG;
    }

    public void setColorG(int colorG) {
        this.colorG = ShapeRenderer.clamp(colorG, 0, 255);
    }

    public int getColorB() {
        return colorB;
    }

    public void setColorB(int colorB) {
        this.colorB = ShapeRenderer.clamp(colorB, 0, 255);
    }

    public int getColorA() {
        return colorA;
    }

    public void setColorA(int colorA) {
        this.colorA = ShapeRenderer.clamp(colorA, 6, 150);
    }

    public static void drawCleanRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        ShapeRenderer.drawRoundedRect(matrix, x, y, width, height, radius, color);
    }

    public static int argb(int a, int r, int g, int b) {
        return ShapeRenderer.argb(a, r, g, b);
    }

    public static int multiplyAlpha(int color, float alpha) {
        return ShapeRenderer.multiplyAlpha(color, alpha);
    }

    private void updateAnimationDelta() {
        long now = System.currentTimeMillis();
        AnimationUtil.setDelta(now - lastMS);
        lastMS = now;
    }

    private List<IslandContent> collectContents(MinecraftClient client, TextRenderer textRenderer) {
        List<IslandContent> active = new ArrayList<>();

        for (TimedIslandContent content : new ArrayList<>(timedContents)) {
            if (content.isAlive()) {
                active.add(content.toContent(textRenderer));
            } else {
                timedContents.remove(content);
            }
        }

        IslandContent containerContent = containerPreview.createContent(client);
        if (containerContent != null) {
            active.add(containerContent);
        }

        active.addAll(frameContents);
        frameContents.clear();

        int maxWeight = active.stream().map(IslandContent::weight).max(Comparator.naturalOrder()).orElse(-1);
        if (maxWeight >= 0) {
            active.removeIf(content -> content.weight() < maxWeight);
        }

        return active;
    }

    private void updateBounds(MinecraftClient client, TextRenderer textRenderer, String defaultMeta, List<IslandContent> contents) {
        int screenWidth = client.getWindow().getScaledWidth();
        float targetWidth = IslandLayout.targetWidth(textRenderer, title, defaultMeta, paddingW, textSpacing, contents);
        float targetHeight = IslandLayout.targetHeight(textRenderer, paddingH, contents);

        targetWidth = IslandLayout.clampTargetWidth(targetWidth, screenWidth);
        width = AnimationUtil.smooth(width, targetWidth, 0.2F);
        height = AnimationUtil.smooth(height, targetHeight, 0.2F);
        renderX = AnimationUtil.smooth(renderX, (screenWidth - width) / 2.0F, 0.2F);
    }

    private String defaultMeta(MinecraftClient client) {
        String playerName = client.player == null ? client.getSession().getUsername() : client.player.getName().getString();
        String ping = "Pinging...";
        if (client.player != null && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null && entry.getLatency() > 0) {
                ping = entry.getLatency() + " ping";
            }
        }
        return " | " + playerName + " | " + client.getCurrentFps() + "fps | " + ping;
    }

    private IslandRenderState currentState(float alpha) {
        return new IslandRenderState(renderX, islandY, width, height, alpha);
    }

    private int backgroundColor() {
        return ShapeRenderer.argb(colorA, colorR, colorG, colorB);
    }

    private static String clean(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    public enum ContentType {
        MODULE,
        SUCCESS,
        WARNING,
        INFO
    }

    @FunctionalInterface
    public interface ContentRenderer {
        void render(DrawContext context, float x, float y, float islandWidth, float alpha);
    }
}
