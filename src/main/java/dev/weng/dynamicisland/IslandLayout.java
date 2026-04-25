package dev.weng.dynamicisland;

import net.minecraft.client.font.TextRenderer;

import java.util.List;

final class IslandLayout {
    static final float TOP_Y = 15.0F;
    static final float MIN_WIDTH = 92.0F;
    static final float MIN_HEIGHT = 26.0F;
    static final int TEXT_WHITE = 0xFFFFFFFF;

    private IslandLayout() {
    }

    static float targetWidth(TextRenderer textRenderer, String title, String defaultMeta, float paddingW, float textSpacing, List<IslandContent> contents) {
        if (!contents.isEmpty()) {
            float maxWidth = MIN_WIDTH;
            for (IslandContent content : contents) {
                maxWidth = Math.max(maxWidth, content.width());
            }
            return maxWidth;
        }

        return textRenderer.getWidth(title) + textRenderer.getWidth(defaultMeta) + paddingW + textSpacing;
    }

    static float targetHeight(TextRenderer textRenderer, float paddingH, List<IslandContent> contents) {
        if (!contents.isEmpty()) {
            float totalHeight = 0.0F;
            for (IslandContent content : contents) {
                totalHeight += content.height();
            }
            return Math.max(MIN_HEIGHT, totalHeight);
        }

        return Math.max(MIN_HEIGHT, textRenderer.fontHeight + paddingH + 8.0F);
    }

    static float clampTargetWidth(float targetWidth, int screenWidth) {
        return Math.max(MIN_WIDTH, Math.min(targetWidth, screenWidth - 20.0F));
    }

    static int centeredTextY(TextRenderer textRenderer, IslandRenderState state) {
        return Math.round(state.y() + (state.height() - textRenderer.fontHeight) / 2.0F);
    }
}
