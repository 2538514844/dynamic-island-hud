package dev.weng.dynamicisland;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.ladysnake.satin.api.event.ShaderEffectRenderCallback;
import org.ladysnake.satin.api.managed.ManagedShaderEffect;
import org.ladysnake.satin.api.managed.ShaderEffectManager;
import org.lwjgl.glfw.GLFW;

public final class DynamicIslandClient implements ClientModInitializer {
    private static final Identifier BLUR_SHADER = Identifier.of("dynamic_island", "shaders/post/dynamic_island_blur.json");

    public static final DynamicIslandManager ISLAND = new DynamicIslandManager();

    public static KeyBinding toggleKey;
    public static KeyBinding playerNameKey;
    public static KeyBinding guiKey;

    private static ManagedShaderEffect blurEffect;
    private static boolean blurDisabled;

    @Override
    public void onInitializeClient() {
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

        blurEffect = ShaderEffectManager.getInstance().manage(BLUR_SHADER);
        ShaderEffectRenderCallback.EVENT.register(DynamicIslandClient::renderBlurEffect);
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

    private static void renderBlurEffect(float tickDelta) {
        if (blurDisabled || blurEffect == null) {
            return;
        }

        try {
            ISLAND.renderBlur(blurEffect, tickDelta);
        } catch (RuntimeException ignored) {
            blurDisabled = true;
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
