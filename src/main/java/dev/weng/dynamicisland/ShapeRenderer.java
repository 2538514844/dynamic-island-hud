package dev.weng.dynamicisland;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Vector2f;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ShapeRenderer {
    private static final float GOLDBOUNCE_PADDING = 1.0F;
    private static ShaderProgram goldBounceRoundedShader;
    private static boolean goldBounceShaderFailed;

    private ShapeRenderer() {
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        if (width <= 0.0F || height <= 0.0F || (color >>> 24) <= 0) {
            return;
        }

        float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));
        try {
            drawGoldBounceRoundedRect(matrix, x, y, width, height, clampedRadius, GOLDBOUNCE_PADDING, -1.0F, color);
        } catch (RuntimeException ignored) {
            drawRoundedRectGeometry(matrix, x, y, width, height, clampedRadius, color);
        }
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

        try {
            drawGoldBounceRoundedRect(matrix, x, y, width, height, clampedRadius, Math.max(GOLDBOUNCE_PADDING, t + 1.0F), t, color);
        } catch (RuntimeException ignored) {
            drawRoundedRectStrokeGeometry(matrix, x, y, width, height, clampedRadius, t, color);
        }
    }

    private static void drawGoldBounceRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, float padding, float borderThickness, int color) {
        ShaderProgram shader = getGoldBounceRoundedShader();
        setUniform(shader, "RectSize", width, height);
        setUniform(shader, "Radius", radius);
        setUniform(shader, "Padding", padding);
        setUniform(shader, "BorderThickness", borderThickness);
        setUniform(shader, "Smoothness", borderThickness >= 0.0F ? 1.35F : 1.0F);

        float drawX = x - padding;
        float drawY = y - padding;
        float drawW = width + padding * 2.0F;
        float drawH = height + padding * 2.0F;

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

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static ShaderProgram getGoldBounceRoundedShader() {
        if (goldBounceRoundedShader != null) {
            return goldBounceRoundedShader;
        }
        if (goldBounceShaderFailed) {
            throw new IllegalStateException("GoldBounce rounded shader is unavailable");
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getResourceManager() == null) {
            goldBounceShaderFailed = true;
            throw new IllegalStateException("Minecraft resource manager is unavailable");
        }

        try {
            goldBounceRoundedShader = new ShaderProgram(client.getResourceManager(), "dynamic_island_goldbounce_rounded_rect", VertexFormats.POSITION_TEXTURE_COLOR);
            return goldBounceRoundedShader;
        } catch (IOException exception) {
            goldBounceShaderFailed = true;
            throw new IllegalStateException("Unable to load GoldBounce rounded shader", exception);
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
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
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
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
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
