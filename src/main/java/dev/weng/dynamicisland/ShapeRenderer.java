package dev.weng.dynamicisland;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

public final class ShapeRenderer {
    private ShapeRenderer() {
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        if (width <= 0.0F || height <= 0.0F || (color >>> 24) <= 0) {
            return;
        }

        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        drawRoundedRectGeometry(matrix, x, y, width, height, clampedRadius, color);
    }

    public static void drawSoftRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        drawRoundedRect(matrix, x - 0.9F, y - 0.9F, width + 1.8F, height + 1.8F, radius + 0.9F, multiplyAlpha(color, 0.14F));
        drawRoundedRect(matrix, x - 0.35F, y - 0.35F, width + 0.7F, height + 0.7F, radius + 0.35F, multiplyAlpha(color, 0.30F));
        drawRoundedRect(matrix, x, y, width, height, radius, color);
    }

    public static void drawRoundedRectStroke(Matrix4f matrix, float x, float y, float width, float height, float radius, float thickness, int color) {
        if (width <= 0.0F || height <= 0.0F || thickness <= 0.0F || (color >>> 24) <= 0) {
            return;
        }

        float t = Math.min(thickness, Math.min(width, height) / 2.0F);
        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        float innerWidth = width - t * 2.0F;
        float innerHeight = height - t * 2.0F;
        if (innerWidth <= 0.0F || innerHeight <= 0.0F) {
            drawRoundedRect(matrix, x, y, width, height, clampedRadius, color);
            return;
        }

        drawRoundedRectStrokeGeometry(matrix, x, y, width, height, clampedRadius, t, color);
    }

    public static void restoreGuiState() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.resetTextureMatrix();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableBlend();
        RenderSystem.enableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
    }

    public static void flushGui(DrawContext context) {
        context.draw();
        restoreGuiState();
    }

    private static void drawRoundedRectGeometry(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);

        buffer.vertex(matrix, x + width / 2.0F, y + height / 2.0F, 0.0F).color(color);
        int segments = Math.max(18, Math.min(32, Math.round(clampedRadius * 2.0F)));
        float right = x + width - clampedRadius;
        float bottom = y + height - clampedRadius;
        float left = x + clampedRadius;
        float top = y + clampedRadius;
        float[][] corners = new float[][]{
                {right, top, (float) (-Math.PI / 2.0D)},
                {right, bottom, 0.0F},
                {left, bottom, (float) (Math.PI / 2.0D)},
                {left, top, (float) Math.PI}
        };

        for (float[] corner : corners) {
            for (int i = 0; i <= segments; i++) {
                double angle = corner[2] + (Math.PI / 2.0D) * i / segments;
                buffer.vertex(
                        matrix,
                        corner[0] + clampedRadius * (float) Math.cos(angle),
                        corner[1] + clampedRadius * (float) Math.sin(angle),
                        0.0F
                ).color(color);
            }
        }

        buffer.vertex(matrix, right, y, 0.0F).color(color);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        restoreGuiState();
    }

    private static void drawRoundedRectStrokeGeometry(Matrix4f matrix, float x, float y, float width, float height, float clampedRadius, float thickness, int color) {
        float t = Math.min(thickness, Math.min(width, height) / 2.0F);
        float innerWidth = width - t * 2.0F;
        float innerHeight = height - t * 2.0F;
        if (innerWidth <= 0.0F || innerHeight <= 0.0F) {
            drawRoundedRectGeometry(matrix, x, y, width, height, clampedRadius, color);
            return;
        }

        int segments = Math.max(18, Math.min(32, Math.round(clampedRadius * 2.0F)));
        List<Vector2f> outer = roundedRectPoints(x, y, width, height, clampedRadius, segments);
        List<Vector2f> inner = roundedRectPoints(x + t, y + t, innerWidth, innerHeight, Math.max(0.0F, clampedRadius - t), segments);
        if (outer.isEmpty() || outer.size() != inner.size()) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= outer.size(); i++) {
            Vector2f outerPoint = outer.get(i % outer.size());
            Vector2f innerPoint = inner.get(i % inner.size());
            buffer.vertex(matrix, outerPoint.x, outerPoint.y, 0.0F).color(color);
            buffer.vertex(matrix, innerPoint.x, innerPoint.y, 0.0F).color(color);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        restoreGuiState();
    }

    private static List<Vector2f> roundedRectPoints(float x, float y, float width, float height, float radius, int segments) {
        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        float right = x + width - clampedRadius;
        float bottom = y + height - clampedRadius;
        float left = x + clampedRadius;
        float top = y + clampedRadius;
        float[][] corners = new float[][]{
                {right, top, (float) (-Math.PI / 2.0D)},
                {right, bottom, 0.0F},
                {left, bottom, (float) (Math.PI / 2.0D)},
                {left, top, (float) Math.PI}
        };

        List<Vector2f> points = new ArrayList<>((segments + 1) * 4);
        for (float[] corner : corners) {
            for (int i = 0; i <= segments; i++) {
                double angle = corner[2] + (Math.PI / 2.0D) * i / segments;
                points.add(new Vector2f(
                        corner[0] + clampedRadius * (float) Math.cos(angle),
                        corner[1] + clampedRadius * (float) Math.sin(angle)
                ));
            }
        }
        return points;
    }

    public static int argb(int a, int r, int g, int b) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | b & 255;
    }

    public static int multiplyAlpha(int color, float alpha) {
        int sourceAlpha = color >>> 24;
        int scaledAlpha = clamp(Math.round(sourceAlpha * clamp(alpha, 0.0F, 1.0F)), 0, 255);
        return scaledAlpha << 24 | color & 0x00FFFFFF;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
