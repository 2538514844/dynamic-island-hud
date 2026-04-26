package dev.weng.dynamicisland;

import dev.weng.dynamicisland.animation.AnimTimeUtil;
import dev.weng.dynamicisland.animation.Direction;
import dev.weng.dynamicisland.animation.impl.EaseOutExpo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;

final class TimedIslandContent {
    private final DynamicIslandManager.ContentType type;
    private final String title;
    private final String description;
    private final EaseOutExpo animation;
    private final AnimTimeUtil timer = new AnimTimeUtil();
    private final long time;

    TimedIslandContent(DynamicIslandManager.ContentType type, String title, String description, long time) {
        this.type = type;
        this.title = title;
        this.description = description;
        this.time = time;
        this.animation = new EaseOutExpo(type == DynamicIslandManager.ContentType.MODULE ? 300 : 800, 1.0D);
    }

    boolean isAlive() {
        return !timer.hasTimeElapsed(time);
    }

    IslandContent toContent(TextRenderer textRenderer) {
        int contentWidth = 50 + Math.max(textRenderer.getWidth(title), textRenderer.getWidth(description));
        return new IslandContent(this::render, Math.max(120, contentWidth), 40, PriorityUtil.LOW);
    }

    private void render(DrawContext context, float x, float y, float islandWidth, float alpha) {
        if (timer.hasTimeElapsed(Math.max(0L, time - 220L))) {
            animation.setDirection(Direction.BACKWARDS);
        }

        float iconProgress = (float) animation.getOutput();
        int iconColor = switch (type) {
            case SUCCESS -> 0xC85F8F50;
            case WARNING -> 0xC88F5050;
            case INFO -> 0xC8307593;
            case MODULE -> 0xC8808080;
        };

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;

        ShapeRenderer.drawRoundedRect(matrix, x + 7.0F, y + 8.0F, 24.0F, 24.0F, 7.0F, ShapeRenderer.multiplyAlpha(iconColor, alpha));
        if (type == DynamicIslandManager.ContentType.MODULE) {
            ShapeRenderer.drawRoundedRect(matrix, x + 9.0F, y + 15.0F, 20.0F, 10.0F, 5.0F, ShapeRenderer.multiplyAlpha(0xFF242424, alpha));
            ShapeRenderer.drawRoundedRect(matrix, x + 10.0F + iconProgress * 9.0F, y + 16.0F, 8.0F, 8.0F, 4.0F, ShapeRenderer.multiplyAlpha(0xFFE8E8E8, alpha));
        } else if (type == DynamicIslandManager.ContentType.INFO) {
            ShapeRenderer.drawRoundedRect(matrix, x + 18.0F, y + 11.0F, 1.5F, 18.0F * iconProgress, 0.75F, ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha));
            ShapeRenderer.drawRoundedRect(matrix, x + 10.0F, y + 19.0F, 18.0F * iconProgress, 1.5F, 0.75F, ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha));
        } else {
            String glyph = type == DynamicIslandManager.ContentType.SUCCESS ? "Y" : "!";
            int glyphX = Math.round(x + 19.0F - textRenderer.getWidth(glyph) / 2.0F);
            ShapeRenderer.flushGui(context);
            context.drawText(textRenderer, glyph, glyphX, Math.round(y + 14.0F), ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha * Math.max(0.35F, iconProgress)), false);
        }

        ShapeRenderer.flushGui(context);
        context.drawText(textRenderer, title, Math.round(x + 38.0F), Math.round(y + 8.0F), ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha), false);
        context.drawText(textRenderer, description, Math.round(x + 38.0F), Math.round(y + 23.0F), ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha), false);
    }
}
