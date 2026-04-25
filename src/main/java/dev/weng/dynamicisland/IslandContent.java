package dev.weng.dynamicisland;

import net.minecraft.client.gui.DrawContext;

final class IslandContent {
    private final IslandContentRenderer renderer;
    private final int width;
    private final int height;
    private final int weight;

    IslandContent(IslandContentRenderer renderer, int width, int height, int weight) {
        this.renderer = renderer;
        this.width = width;
        this.height = height;
        this.weight = weight;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    int weight() {
        return weight;
    }

    void render(DrawContext context, float x, float y, float islandWidth, float alpha) {
        renderer.render(context, x, y, islandWidth, alpha);
    }
}
