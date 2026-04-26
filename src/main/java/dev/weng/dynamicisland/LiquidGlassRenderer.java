package dev.weng.dynamicisland;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

final class LiquidGlassRenderer {
    private static final boolean LIQUID_SHADER_REGISTRATION_ENABLED = false;
    private static final boolean LIQUID_SHADER_DRAW_ENABLED = true;
    private static final boolean BACKDROP_SAMPLING_ENABLED = true;
    private static final float PADDING = 9.0F;
    private static final float RING_INSET = 7.5F;
    private static final float BLUR_RADIUS = 5.2F;
    private static final float DISPLACEMENT = 30.0F;
    private static final float LENS_STRENGTH = 2.35F;
    private static final float GLASS_OPACITY = 1.25F;
    private static final float HIGHLIGHT = 0.10F;
    private static final int STABLE_FRAME_REQUIREMENT = 8;
    private static final int RESIZE_SETTLE_FRAMES = 3;
    private static final int FAILURE_COOLDOWN_FRAMES = 90;

    private static ShaderProgram shader;
    private static SimpleFramebuffer backdrop;
    private static int pendingMainFbo = -1;
    private static int pendingTextureWidth = -1;
    private static int pendingTextureHeight = -1;
    private static int lastMainFbo = -1;
    private static int lastTextureWidth = -1;
    private static int lastTextureHeight = -1;
    private static int stableFrames;
    private static int resizeSettleFrames;
    private static int failureCooldownFrames;

    private LiquidGlassRenderer() {
    }

    static void setShader(ShaderProgram shader) {
        LiquidGlassRenderer.shader = shader;
    }

    static boolean isBackdropSamplingEnabled() {
        return BACKDROP_SAMPLING_ENABLED;
    }

    static boolean shouldRegisterShader() {
        return LIQUID_SHADER_REGISTRATION_ENABLED;
    }

    static void draw(DrawContext context, float x, float y, float width, float height, float radius, int tintColor) {
        if (!BACKDROP_SAMPLING_ENABLED) {
            invalidateBackdrop();
            if (!LIQUID_SHADER_DRAW_ENABLED || shader == null || width <= 0.0F || height <= 0.0F || (tintColor >>> 24) <= 0) {
                AaShapeRenderer.drawRoundedRect(context, x, y, width, height, radius, tintColor);
                return;
            }
            drawShader(context, x, y, width, height, radius, tintColor, false);
            return;
        }

        if (shader == null || width <= 0.0F || height <= 0.0F || (tintColor >>> 24) <= 0 || !tryCopyBackdrop()) {
            AaShapeRenderer.drawRoundedRect(context, x, y, width, height, radius, tintColor);
            return;
        }

        drawShader(context, x, y, width, height, radius, tintColor, true);
    }

    private static void drawShader(DrawContext context, float x, float y, float width, float height, float radius, int tintColor, boolean useBackdrop) {
        ShapeRenderer.flushGui(context);

        float clampedRadius = ShapeRenderer.clamp(radius, 0.0F, Math.min(width, height) * 0.5F);
        float drawX = x - PADDING;
        float drawY = y - PADDING;
        float drawW = width + PADDING * 2.0F;
        float drawH = height + PADDING * 2.0F;
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();

        setUniform(shader, "RectSize", width, height);
        setUniform(shader, "Radius", clampedRadius);
        setUniform(shader, "Padding", PADDING);
        setUniform(shader, "RingInset", Math.min(RING_INSET, Math.max(1.0F, clampedRadius - 1.0F)));
        setUniform(shader, "BlurRadius", BLUR_RADIUS);
        setUniform(shader, "DisplacementScale", DISPLACEMENT);
        setUniform(shader, "LensStrength", LENS_STRENGTH);
        setUniform(shader, "GlassOpacity", GLASS_OPACITY);
        setUniform(shader, "HighlightStrength", HIGHLIGHT);
        setUniform(shader, "UseBackdrop", useBackdrop ? 1.0F : 0.0F);
        float screenWidth = screenWidth();
        float screenHeight = screenHeight();
        setUniform(shader, "ScreenSize", screenWidth, screenHeight);
        setUniform(shader, "GuiScale", guiScaleX(screenWidth), guiScaleY(screenHeight));

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (useBackdrop) {
                RenderSystem.setShaderTexture(0, backdrop.getColorAttachment());
                shader.addSampler("Sampler0", backdrop.getColorAttachment());
            }

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            buffer.vertex(matrix, drawX, drawY + drawH, 0.0F).texture(0.0F, 1.0F).color(tintColor);
            buffer.vertex(matrix, drawX + drawW, drawY + drawH, 0.0F).texture(1.0F, 1.0F).color(tintColor);
            buffer.vertex(matrix, drawX + drawW, drawY, 0.0F).texture(1.0F, 0.0F).color(tintColor);
            buffer.vertex(matrix, drawX, drawY, 0.0F).texture(0.0F, 0.0F).color(tintColor);
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        } finally {
            ShapeRenderer.restoreGuiState();
        }
    }

    private static boolean copyBackdrop() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getFramebuffer() == null) {
            return false;
        }

        Framebuffer main = client.getFramebuffer();
        if (main.textureWidth <= 0 || main.textureHeight <= 0) {
            return false;
        }

        if (failureCooldownFrames > 0) {
            failureCooldownFrames--;
            main.beginWrite(false);
            return false;
        }

        if (main.fbo != pendingMainFbo || main.textureWidth != pendingTextureWidth || main.textureHeight != pendingTextureHeight) {
            pendingMainFbo = main.fbo;
            pendingTextureWidth = main.textureWidth;
            pendingTextureHeight = main.textureHeight;
            stableFrames = 0;
            invalidateBackdrop();
            main.beginWrite(false);
            return false;
        }

        if (main.fbo != lastMainFbo || main.textureWidth != lastTextureWidth || main.textureHeight != lastTextureHeight || backdrop == null) {
            stableFrames++;
            if (stableFrames < STABLE_FRAME_REQUIREMENT) {
                main.beginWrite(false);
                return false;
            }
            recreateBackdrop(main);
            resizeSettleFrames = RESIZE_SETTLE_FRAMES;
            main.beginWrite(false);
            return false;
        }

        if (resizeSettleFrames > 0) {
            resizeSettleFrames--;
            main.beginWrite(false);
            return false;
        }

        int previousReadFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDrawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean copied = false;
        try {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, backdrop.fbo);
            if (GL30.glCheckFramebufferStatus(GL30.GL_READ_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE
                    || GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                failBackdrop();
                return false;
            }

            drainGlErrors();
            GlStateManager._glBlitFrameBuffer(
                    0,
                    0,
                    main.textureWidth,
                    main.textureHeight,
                    0,
                    0,
                    backdrop.textureWidth,
                    backdrop.textureHeight,
                    GL11.GL_COLOR_BUFFER_BIT,
                    GL11.GL_NEAREST
            );
            copied = GL11.glGetError() == GL11.GL_NO_ERROR;
            if (!copied) {
                failBackdrop();
            }
            return copied;
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousReadFramebuffer);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDrawFramebuffer);
            main.beginWrite(false);
        }
    }

    private static boolean tryCopyBackdrop() {
        try {
            return copyBackdrop();
        } catch (RuntimeException exception) {
            failBackdrop();
            return false;
        }
    }

    private static void recreateBackdrop(Framebuffer main) {
        invalidateBackdrop();
        backdrop = new SimpleFramebuffer(main.textureWidth, main.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
        backdrop.setTexFilter(GL11.GL_LINEAR);
        lastMainFbo = main.fbo;
        lastTextureWidth = main.textureWidth;
        lastTextureHeight = main.textureHeight;
    }

    private static void invalidateBackdrop() {
        if (backdrop != null) {
            backdrop.delete();
            backdrop = null;
        }
        lastMainFbo = -1;
        lastTextureWidth = -1;
        lastTextureHeight = -1;
    }

    private static void failBackdrop() {
        invalidateBackdrop();
        failureCooldownFrames = FAILURE_COOLDOWN_FRAMES;
    }

    private static void drainGlErrors() {
        int guard = 0;
        while (guard++ < 8 && GL11.glGetError() != GL11.GL_NO_ERROR) {
            // Drop stale GL errors so the blit result is judged on this copy only.
        }
    }

    private static float screenWidth() {
        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer main = client == null ? null : client.getFramebuffer();
        return main == null || main.textureWidth <= 0 ? 1.0F : main.textureWidth;
    }

    private static float screenHeight() {
        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer main = client == null ? null : client.getFramebuffer();
        return main == null || main.textureHeight <= 0 ? 1.0F : main.textureHeight;
    }

    private static float guiScaleX(float screenWidth) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null || client.getWindow().getScaledWidth() <= 0) {
            return 1.0F;
        }
        return screenWidth / (float) client.getWindow().getScaledWidth();
    }

    private static float guiScaleY(float screenHeight) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null || client.getWindow().getScaledHeight() <= 0) {
            return 1.0F;
        }
        return screenHeight / (float) client.getWindow().getScaledHeight();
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
