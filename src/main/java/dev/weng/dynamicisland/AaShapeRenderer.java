package dev.weng.dynamicisland;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

final class AaShapeRenderer {
    private static final boolean ENABLED = true;
    private static final float BASE_PADDING = 1.0F;
    private static ShaderProgram roundedShader;

    private AaShapeRenderer() {
    }

    static void setRoundedShader(ShaderProgram shader) {
        roundedShader = shader;
    }

    static void drawRoundedRect(DrawContext context, float x, float y, float width, float height, float radius, int color) {
        if (!canUseShader(width, height, color)) {
            ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), x, y, width, height, radius, color);
            return;
        }

        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        drawRoundedRectShader(context, x, y, width, height, clampedRadius, BASE_PADDING, -1.0F, color, 1.0F);
    }

    static void drawRoundedRectStroke(DrawContext context, float x, float y, float width, float height, float radius, float thickness, int color) {
        if (width <= 0.0F || height <= 0.0F || thickness <= 0.0F || (color >>> 24) <= 0) {
            return;
        }

        float t = Math.min(thickness, Math.min(width, height) / 2.0F);
        float innerWidth = width - t * 2.0F;
        float innerHeight = height - t * 2.0F;
        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        if (!canUseShader(width, height, color) || innerWidth <= 0.0F || innerHeight <= 0.0F) {
            ShapeRenderer.drawRoundedRectStroke(context.getMatrices().peek().getPositionMatrix(), x, y, width, height, clampedRadius, t, color);
            return;
        }

        drawRoundedRectShader(context, x, y, width, height, clampedRadius, Math.max(BASE_PADDING, t + 1.0F), t, color, 1.35F);
    }

    private static boolean canUseShader(float width, float height, int color) {
        return ENABLED && roundedShader != null && width > 0.0F && height > 0.0F && (color >>> 24) > 0;
    }

    private static void drawRoundedRectShader(DrawContext context, float x, float y, float width, float height, float radius, float padding, float borderThickness, int color, float smoothness) {
        ShaderProgram shader = roundedShader;
        if (shader == null) {
            ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), x, y, width, height, radius, color);
            return;
        }

        ShapeRenderer.flushGui(context);
        setUniform(shader, "RectSize", width, height);
        setUniform(shader, "Radius", radius);
        setUniform(shader, "Padding", padding);
        setUniform(shader, "BorderThickness", borderThickness);
        setUniform(shader, "Smoothness", smoothness);

        float drawX = x - padding;
        float drawY = y - padding;
        float drawW = width + padding * 2.0F;
        float drawH = height + padding * 2.0F;
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            buffer.vertex(matrix, drawX, drawY + drawH, 0.0F).texture(0.0F, 1.0F).color(color);
            buffer.vertex(matrix, drawX + drawW, drawY + drawH, 0.0F).texture(1.0F, 1.0F).color(color);
            buffer.vertex(matrix, drawX + drawW, drawY, 0.0F).texture(1.0F, 0.0F).color(color);
            buffer.vertex(matrix, drawX, drawY, 0.0F).texture(0.0F, 0.0F).color(color);
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        } finally {
            ShapeRenderer.restoreGuiState();
            ShapeRenderer.flushGui(context);
        }
    }

    private static void setUniform(ShaderProgram shader, String name, float value) {
        GlUniform uniform = shader.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }

    private static void setUniform(ShaderProgram shader, String name, float x, float y) {
        GlUniform uniform = shader.getUniform(name);
        if (uniform != null) {
            uniform.set(x, y);
        }
    }
}
