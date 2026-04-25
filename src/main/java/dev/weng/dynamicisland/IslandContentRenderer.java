package dev.weng.dynamicisland;

import net.minecraft.client.gui.DrawContext;

@FunctionalInterface
interface IslandContentRenderer {
    void render(DrawContext context, float x, float y, float islandWidth, float alpha);
}
