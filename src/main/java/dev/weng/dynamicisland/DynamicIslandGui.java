package dev.weng.dynamicisland;

import dev.weng.dynamicisland.animation.Direction;
import dev.weng.dynamicisland.animation.impl.EaseOutExpo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class DynamicIslandGui extends Screen {
    private final DynamicIslandManager island = DynamicIslandClient.ISLAND;
    private final EaseOutExpo showAnimation = new EaseOutExpo(260, 1.0D);
    private final List<MiniSlider> sliders = new ArrayList<>();
    private final List<MiniButton> buttons = new ArrayList<>();

    private boolean closing;
    private TextFieldWidget titleInput;

    public DynamicIslandGui() {
        super(Text.literal("Dynamic Island Settings"));
    }

    @Override
    protected void init() {
        showAnimation.setDirection(Direction.FORWARDS);
        closing = false;

        int cx = width / 2;
        int py = height / 2 - 123;

        titleInput = new TextFieldWidget(textRenderer, cx - 112, py + 36, 224, 18, Text.literal("Title"));
        titleInput.setMaxLength(96);
        titleInput.setDrawsBackground(false);
        titleInput.setText(island.getTitle());
        titleInput.setChangedListener(island::setTitle);
        addSelectableChild(titleInput);

        sliders.clear();
        sliders.add(new MiniSlider(cx - 112, py + 68, 224, 12, "Island Y", 0, 120, island.getIslandY(), island::setIslandY));
        sliders.add(new MiniSlider(cx - 112, py + 94, 224, 12, "Text Gap", 0, 32, island.getTextSpacing(), island::setTextSpacing));
        sliders.add(new MiniSlider(cx - 112, py + 120, 224, 12, "Padding", 10, 120, island.getPaddingW(), island::setPaddingW));
        sliders.add(new MiniSlider(cx - 112, py + 146, 104, 12, "Red", 0, 255, island.getColorR(), value -> island.setColorR(value.intValue())));
        sliders.add(new MiniSlider(cx + 8, py + 146, 104, 12, "Green", 0, 255, island.getColorG(), value -> island.setColorG(value.intValue())));
        sliders.add(new MiniSlider(cx - 112, py + 172, 104, 12, "Blue", 0, 255, island.getColorB(), value -> island.setColorB(value.intValue())));
        sliders.add(new MiniSlider(cx + 8, py + 172, 104, 12, "Alpha", 6, 150, island.getColorA(), value -> island.setColorA(value.intValue())));

        buttons.clear();
        buttons.add(new MiniButton(cx - 112, py + 205, 68, 18, "Info", () -> island.addContent(DynamicIslandManager.ContentType.INFO, "Info", "Dynamic Island event", 2200L)));
        buttons.add(new MiniButton(cx - 34, py + 205, 68, 18, "Success", () -> island.addContent(DynamicIslandManager.ContentType.SUCCESS, "Success", "Action completed", 2200L)));
        buttons.add(new MiniButton(cx + 44, py + 205, 68, 18, "Warning", () -> island.addContent(DynamicIslandManager.ContentType.WARNING, "Warning", "Something changed", 2200L)));
    }

    @Override
    public void close() {
        closing = true;
        showAnimation.setDirection(Direction.BACKWARDS);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, width, height, 0x64000000, 0x64000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        float progress = (float) showAnimation.getOutput();
        if (closing && progress <= 0.01F) {
            super.close();
            return;
        }
        if (progress <= 0.01F) {
            return;
        }

        renderBackground(context, mouseX, mouseY, delta);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        float cx = width / 2.0F;
        float cy = height / 2.0F;
        matrices.translate(cx, cy, 0.0F);
        matrices.scale(progress, progress, 1.0F);
        matrices.translate(-cx, -cy, 0.0F);

        float panelW = 272.0F;
        float panelH = 245.0F;
        float px = cx - panelW / 2.0F;
        float py = cy - panelH / 2.0F;
        int panelColor = ShapeRenderer.multiplyAlpha(ShapeRenderer.argb(island.getColorA(), island.getColorR(), island.getColorG(), island.getColorB()), progress);

        ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), px, py, panelW, panelH, 10.5F, panelColor);

        context.drawCenteredTextWithShadow(textRenderer, "Dynamic Island", (int) cx, (int) py + 12, 0xFFFFFFFF);
        context.drawText(textRenderer, "Title", titleInput.getX() - 6, titleInput.getY() - 14, 0xFFBFC4CC, false);
        ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), titleInput.getX() - 6, titleInput.getY() - 4, titleInput.getWidth() + 12, titleInput.getHeight() + 8, 8.0F, 0x78000000);
        titleInput.render(context, mouseX, mouseY, delta);

        for (MiniSlider slider : sliders) {
            slider.render(context, mouseX, mouseY);
        }
        for (MiniButton button : buttons) {
            button.render(context, mouseX, mouseY);
        }

        matrices.pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (MiniButton miniButton : buttons) {
            if (miniButton.mouseClicked(mouseX, mouseY)) {
                return true;
            }
        }
        for (MiniSlider slider : sliders) {
            if (slider.mouseClicked(mouseX, mouseY)) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (MiniSlider slider : sliders) {
            if (slider.dragging) {
                slider.update(mouseX);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (MiniSlider slider : sliders) {
            slider.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private static final class MiniSlider {
        private final float x;
        private final float y;
        private final float w;
        private final float h;
        private final float min;
        private final float max;
        private final String name;
        private final Consumer<Float> onChange;
        private float current;
        private boolean dragging;

        private MiniSlider(float x, float y, float w, float h, String name, float min, float max, float current, Consumer<Float> onChange) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.name = name;
            this.min = min;
            this.max = max;
            this.current = current;
            this.onChange = onChange;
        }

        private void render(DrawContext context, int mouseX, int mouseY) {
            float percent = (current - min) / (max - min);
            float thumbW = Math.max(0.0F, Math.min(w, w * percent));
            boolean hovered = contains(mouseX, mouseY);

            ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), x, y, w, h, h / 2.0F, hovered ? 0xA8000000 : 0x84000000);
            if (thumbW > 3.0F) {
                ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), x, y, thumbW, h, h / 2.0F, 0xFFE1E7EF);
            }

            MinecraftClient client = MinecraftClient.getInstance();
            context.drawText(client.textRenderer, name + ": " + Math.round(current), (int) x, (int) y - 10, 0xFFE1E7EF, false);
        }

        private boolean mouseClicked(double mx, double my) {
            if (contains(mx, my)) {
                dragging = true;
                update(mx);
                return true;
            }
            return false;
        }

        private void update(double mx) {
            current = min + Math.max(0.0F, Math.min(1.0F, (float) ((mx - x) / w))) * (max - min);
            onChange.accept(current);
        }

        private boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final class MiniButton {
        private final float x;
        private final float y;
        private final float w;
        private final float h;
        private final String label;
        private final Runnable action;

        private MiniButton(float x, float y, float w, float h, String label, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.action = action;
        }

        private void render(DrawContext context, int mouseX, int mouseY) {
            boolean hovered = contains(mouseX, mouseY);
            int color = hovered ? 0xA8FFFFFF : 0x78FFFFFF;
            ShapeRenderer.drawRoundedRect(context.getMatrices().peek().getPositionMatrix(), x, y, w, h, 7.0F, color);

            MinecraftClient client = MinecraftClient.getInstance();
            int textX = (int) (x + w / 2.0F - client.textRenderer.getWidth(label) / 2.0F);
            int textY = (int) (y + h / 2.0F - client.textRenderer.fontHeight / 2.0F);
            context.drawText(client.textRenderer, label, textX, textY, 0xFF111820, false);
        }

        private boolean mouseClicked(double mx, double my) {
            if (contains(mx, my)) {
                action.run();
                return true;
            }
            return false;
        }

        private boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
