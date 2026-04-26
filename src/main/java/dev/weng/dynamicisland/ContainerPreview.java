package dev.weng.dynamicisland;

import dev.weng.dynamicisland.animation.AnimationUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.screen.BrewingStandScreenHandler;
import net.minecraft.screen.Generic3x3ContainerScreenHandler;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

final class ContainerPreview {
    private ScreenHandler trackedHandler;
    private ItemStack[] previousStacks = new ItemStack[0];
    private float[] slotGlow = new float[0];

    IslandContent createContent(MinecraftClient client) {
        if (client.player == null) {
            clear();
            return null;
        }

        ScreenHandler handler = client.player.currentScreenHandler;
        if (handler == null || handler == client.player.playerScreenHandler || !isSupportedContainer(handler)) {
            clear();
            return null;
        }

        int visibleSlots = Math.max(0, handler.slots.size() - 36);
        if (visibleSlots <= 0) {
            clear();
            return null;
        }

        boolean inventoryGrid = usesSlotPositions(handler);
        int columns = containerColumns(handler, visibleSlots);
        int rows = (int) Math.ceil(visibleSlots / (float) columns);
        int contentHeight = inventoryGrid ? rows * 21 : 50;

        return new IslandContent(
                (context, x, y, islandWidth, alpha) -> render(context, handler, visibleSlots, columns, alpha),
                180,
                contentHeight,
                PriorityUtil.TOP
        );
    }

    void clear() {
        trackedHandler = null;
        previousStacks = new ItemStack[0];
        slotGlow = new float[0];
    }

    private boolean isSupportedContainer(ScreenHandler handler) {
        return handler instanceof GenericContainerScreenHandler
                || handler instanceof Generic3x3ContainerScreenHandler
                || handler instanceof AbstractFurnaceScreenHandler
                || handler instanceof BrewingStandScreenHandler;
    }

    private int containerColumns(ScreenHandler handler, int visibleSlots) {
        if (handler instanceof GenericContainerScreenHandler) {
            return 9;
        }
        if (handler instanceof Generic3x3ContainerScreenHandler) {
            return 3;
        }
        return Math.max(1, visibleSlots);
    }

    private boolean usesSlotPositions(ScreenHandler handler) {
        return handler instanceof GenericContainerScreenHandler || handler instanceof Generic3x3ContainerScreenHandler;
    }

    private void render(DrawContext context, ScreenHandler handler, int visibleSlots, int columns, float alpha) {
        ensureTrackedSlots(handler, visibleSlots);

        TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
        boolean empty = true;
        boolean inventoryGrid = usesSlotPositions(handler);
        int rows = (int) Math.ceil(visibleSlots / (float) columns);

        for (int i = 0; i < visibleSlots; i++) {
            if (i >= handler.slots.size()) {
                break;
            }

            Slot slot = handler.slots.get(i);
            int slotX = inventoryGrid ? slot.x + 3 : 5 + 20 * i;
            int slotY = inventoryGrid ? slot.y - 10 : 5;
            int glowX = inventoryGrid ? slotX - 2 : 3 + 20 * i;
            int glowY = inventoryGrid ? slotY - 3 : 3;

            slotGlow[i] = AnimationUtil.smooth(slotGlow[i], 0.0F, 0.3F);

            ItemStack stack = slot.getStack();
            if (!stack.isEmpty()) {
                empty = false;
            }

            if (slotGlow[i] > 1.0F) {
                ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), glowX, glowY, 16.0F, 16.0F, 7.0F, ShapeRenderer.multiplyAlpha(ShapeRenderer.argb((int) slotGlow[i], 220, 220, 220), alpha));
            }

            if (!stack.isEmpty()) {
                ShapeRenderer.flushGui(context);
                context.drawItem(stack, slotX, slotY);
                ShapeRenderer.flushGui(context);
                context.drawItemInSlot(textRenderer, stack, slotX, slotY);
            }
        }

        if (empty) {
            String text = "Empty...";
            int emptyY = inventoryGrid ? rows * 10 - 3 : 20;
            ShapeRenderer.flushGui(context);
            context.drawText(textRenderer, text, Math.round(90.0F - textRenderer.getWidth(text) / 2.0F), emptyY, ShapeRenderer.multiplyAlpha(IslandLayout.TEXT_WHITE, alpha), false);
        }
    }

    private void ensureTrackedSlots(ScreenHandler handler, int visibleSlots) {
        if (trackedHandler != handler || previousStacks.length != visibleSlots) {
            trackedHandler = handler;
            previousStacks = new ItemStack[visibleSlots];
            slotGlow = new float[visibleSlots];
            for (int i = 0; i < visibleSlots && i < handler.slots.size(); i++) {
                previousStacks[i] = handler.slots.get(i).getStack().copy();
            }
            return;
        }

        for (int i = 0; i < visibleSlots && i < handler.slots.size(); i++) {
            ItemStack stack = handler.slots.get(i).getStack();
            ItemStack previous = previousStacks[i] == null ? ItemStack.EMPTY : previousStacks[i];
            if (!ItemStack.areEqual(stack, previous)) {
                slotGlow[i] = 100.0F;
            }
            previousStacks[i] = stack.copy();
        }
    }
}
