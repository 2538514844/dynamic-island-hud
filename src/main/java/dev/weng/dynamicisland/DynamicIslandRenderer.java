package dev.weng.dynamicisland;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.ladysnake.satin.api.managed.ManagedShaderEffect;

import java.util.List;

final class DynamicIslandRenderer {
    private static final float CSS_CENTER_RADIUS = 26.0F;
    private static final float CSS_RING_INSET = 5.0F;
    private static final float CSS_COVER_BLUR = 2.0F;
    private static final float CSS_DISPLACEMENT_SCALE = 26.0F;

    void render(DrawContext context, IslandRenderState state, int backgroundColor, String title, String defaultMeta, float textSpacing, List<IslandContent> contents) {
        MatrixStack matrices = context.getMatrices();

        matrices.push();
        matrices.translate(0.0F, 0.0F, 800.0F);
        matrices.translate(state.centerX(), state.centerY(), 0.0F);
        matrices.scale(state.alpha(), state.alpha(), 1.0F);
        matrices.translate(-state.centerX(), -state.centerY(), 0.0F);

        renderGlassChrome(context, state, backgroundColor);

        context.enableScissor(
                (int) Math.floor(state.x()),
                (int) Math.floor(state.y()),
                (int) Math.ceil(state.x() + state.width()),
                (int) Math.ceil(state.y() + state.height())
        );

        if (contents.isEmpty()) {
            renderDefaultContent(context, state, title, defaultMeta, textSpacing);
        } else {
            renderContents(context, state, contents);
        }

        context.disableScissor();
        matrices.pop();
    }

    void renderBlur(ManagedShaderEffect blurEffect, IslandRenderState state, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null || state.alpha() <= 0.01F) {
            return;
        }

        Window window = client.getWindow();
        double scale = window.getScaleFactor();
        float radius = glassRadius(state);
        blurEffect.setUniformValue("IslandBounds", (float) (state.x() * scale), (float) (state.y() * scale), (float) (state.width() * scale), (float) (state.height() * scale));
        blurEffect.setUniformValue("DockLeftBounds", 0.0F, 0.0F, 0.0F, 0.0F);
        blurEffect.setUniformValue("DockCenterBounds", 0.0F, 0.0F, 0.0F, 0.0F);
        blurEffect.setUniformValue("DockRightBounds", 0.0F, 0.0F, 0.0F, 0.0F);
        blurEffect.setUniformValue("ScreenSize", window.getFramebufferWidth(), window.getFramebufferHeight());
        blurEffect.setUniformValue("BlurRadius", (float) (CSS_COVER_BLUR * scale));
        blurEffect.setUniformValue("CornerRadius", (float) (radius * scale));
        blurEffect.setUniformValue("RingInset", (float) (Math.min(CSS_RING_INSET, Math.max(1.0F, radius - 1.0F)) * scale));
        blurEffect.setUniformValue("DisplacementScale", (float) (CSS_DISPLACEMENT_SCALE * scale));
        blurEffect.render(tickDelta);
    }

    private void renderGlassChrome(DrawContext context, IslandRenderState state, int backgroundColor) {
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        float radius = glassRadius(state);
        int cover = ShapeRenderer.multiplyAlpha(backgroundColor, state.alpha());
        ShapeRenderer.drawRoundedRect(matrix, state.x(), state.y(), state.width(), state.height(), radius, cover);

        renderReflectLayer(matrix, state);
        renderSharpLayer(matrix, state);
    }

    private void renderSharpLayer(Matrix4f matrix, IslandRenderState state) {
        float x = state.x();
        float y = state.y();
        float w = state.width();
        float h = state.height();
        float radius = glassRadius(state);
        float alpha = state.alpha();

        ShapeRenderer.drawRoundedRectStroke(matrix, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, Math.max(0.0F, radius - 1.0F), 1.0F, ShapeRenderer.multiplyAlpha(0x70FFFFFF, alpha));
        ShapeRenderer.drawRoundedRectStroke(matrix, x + 2.0F, y + 2.0F, w - 4.0F, h - 4.0F, Math.max(0.0F, radius - 2.0F), 0.75F, ShapeRenderer.multiplyAlpha(0x28FFFFFF, alpha));
    }

    private void renderReflectLayer(Matrix4f matrix, IslandRenderState state) {
        float x = state.x();
        float y = state.y();
        float w = state.width();
        float h = state.height();
        float radius = glassRadius(state);
        float alpha = state.alpha();

        for (int i = 0; i < 6; i++) {
            float inset = 2.0F + i;
            float fade = 1.0F - i / 6.0F;
            int color = ShapeRenderer.multiplyAlpha(0x24FFFFFF, alpha * fade);
            ShapeRenderer.drawRoundedRectStroke(matrix, x + inset, y + inset, w - inset * 2.0F, h - inset * 2.0F, Math.max(0.0F, radius - inset), 1.0F, color);
        }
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
