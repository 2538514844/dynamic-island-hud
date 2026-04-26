package dev.weng.dynamicisland;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

import java.util.List;

final class DynamicIslandRenderer {
    private static final float CSS_CENTER_RADIUS = 26.0F;

    void render(DrawContext context, IslandRenderState state, int backgroundColor, String title, String defaultMeta, float textSpacing, List<IslandContent> contents) {
        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(0.0F, 0.0F, 800.0F);
        matrices.translate(state.centerX(), state.centerY(), 0.0F);
        matrices.scale(state.alpha(), state.alpha(), 1.0F);
        matrices.translate(-state.centerX(), -state.centerY(), 0.0F);

        try {
            ShapeRenderer.flushGui(context);
            renderGlassChrome(context, state, backgroundColor);
            ShapeRenderer.flushGui(context);

            context.enableScissor(
                    (int) Math.floor(state.x()),
                    (int) Math.floor(state.y()),
                    (int) Math.ceil(state.x() + state.width()),
                    (int) Math.ceil(state.y() + state.height())
            );

            try {
                if (contents.isEmpty()) {
                    renderDefaultContent(context, state, title, defaultMeta, textSpacing);
                } else {
                    renderContents(context, state, contents);
                }
            } finally {
                context.disableScissor();
            }
        } finally {
            ShapeRenderer.flushGui(context);
            matrices.pop();
        }
    }

    private void renderGlassChrome(DrawContext context, IslandRenderState state, int backgroundColor) {
        float radius = glassRadius(state);
        int cover = ShapeRenderer.multiplyAlpha(backgroundColor, state.alpha());
        AaShapeRenderer.drawRoundedRect(context, state.x(), state.y(), state.width(), state.height(), radius, cover);
    }

    private void renderDefaultContent(DrawContext context, IslandRenderState state, String title, String defaultMeta, float textSpacing) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer textRenderer = client.textRenderer;
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();

        float iconSize = 12.0F;
        float iconX = state.x() + 7.0F;
        float iconY = state.y() + (state.height() - iconSize) / 2.0F;
        ShapeRenderer.drawRoundedRect(matrix, iconX, iconY, iconSize, iconSize, iconSize / 2.0F, ShapeRenderer.multiplyAlpha(0xE064D2FF, state.alpha()));
        ShapeRenderer.drawRoundedRect(matrix, iconX + 2.0F, iconY + 2.0F, iconSize - 4.0F, iconSize - 4.0F, (iconSize - 4.0F) / 2.0F, ShapeRenderer.multiplyAlpha(0xAA7C5CFF, state.alpha()));

        int textY = Math.round(state.y() + (state.height() - textRenderer.fontHeight) / 2.0F + 1.0F);
        int titleX = Math.round(state.x() + 24.0F);
        ShapeRenderer.flushGui(context);
        context.drawText(textRenderer, title, titleX, textY, ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, state.alpha()), false);
        context.drawText(textRenderer, defaultMeta, Math.round(titleX + textRenderer.getWidth(title) + textSpacing), textY, ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, state.alpha()), false);
    }

    private void renderContents(DrawContext context, IslandRenderState state, List<IslandContent> contents) {
        MatrixStack matrices = context.getMatrices();
        float renderY = 0.0F;
        for (IslandContent content : contents) {
            matrices.push();
            matrices.translate(state.x(), state.y() + renderY, 0.0F);
            content.render(context, 0.0F, 0.0F, state.width(), state.alpha());
            matrices.pop();
            renderY += content.height();
        }
    }

    private static float glassRadius(IslandRenderState state) {
        return Math.min(CSS_CENTER_RADIUS, state.height() * 0.5F);
    }
}
