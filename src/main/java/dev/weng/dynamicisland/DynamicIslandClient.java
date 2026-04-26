package dev.weng.dynamicisland;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class DynamicIslandClient implements ClientModInitializer {
    public static final DynamicIslandManager ISLAND = new DynamicIslandManager();

    public static KeyBinding toggleKey;
    public static KeyBinding playerNameKey;
    public static KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                Identifier.of("dynamic_island", "rounded_rect"),
                VertexFormats.POSITION_TEXTURE_COLOR,
                AaShapeRenderer::setRoundedShader
        ));
        if (LiquidGlassRenderer.shouldRegisterShader()) {
            CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                    Identifier.of("dynamic_island", "liquid_glass"),
                    VertexFormats.POSITION_TEXTURE_COLOR,
                    LiquidGlassRenderer::setShader
            ));
        }

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.dynamic_island.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                "key.category.dynamic_island"
        ));
        playerNameKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.dynamic_island.player_name",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "key.category.dynamic_island"
        ));
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.dynamic_island.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                "key.category.dynamic_island"
        ));

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            if (MinecraftClient.getInstance().currentScreen == null) {
                ISLAND.render(context);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenEvents.afterRender(screen).register((currentScreen, context, mouseX, mouseY, tickDelta) -> {
                    if (!(currentScreen instanceof DynamicIslandGui)) {
                        ISLAND.render(context);
                    }
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(DynamicIslandClient::handleKeys);
    }

    private static void handleKeys(MinecraftClient client) {
        while (toggleKey.wasPressed()) {
            ISLAND.setVisible(!ISLAND.isVisible());
        }

        while (playerNameKey.wasPressed()) {
            String playerName = client.player == null ? client.getSession().getUsername() : client.player.getName().getString();
            ISLAND.setTitle(playerName);
            ISLAND.addContent(DynamicIslandManager.ContentType.INFO, "Player", playerName, 2200L);
        }

        while (guiKey.wasPressed()) {
            client.setScreen(new DynamicIslandGui());
        }
    }

    public static void setText(String text) {
        ISLAND.setTitle(text);
    }

    public static void addInfo(String title, String description, long timeMs) {
        ISLAND.addContent(DynamicIslandManager.ContentType.INFO, title, description, timeMs);
    }

    public static void addSuccess(String title, String description, long timeMs) {
        ISLAND.addContent(DynamicIslandManager.ContentType.SUCCESS, title, description, timeMs);
    }

    public static void addWarning(String title, String description, long timeMs) {
        ISLAND.addContent(DynamicIslandManager.ContentType.WARNING, title, description, timeMs);
    }

    public static Text text(String value) {
        return Text.literal(value);
    }
}
