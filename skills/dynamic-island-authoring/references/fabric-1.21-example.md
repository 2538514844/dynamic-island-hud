# Fabric 1.21 Dynamic Island Example

This example is intentionally small. Use it as a shape for implementation, not as a full copy-paste mod.

## Client Hook

```java
public final class DynamicIslandClient implements ClientModInitializer {
    public static final DynamicIslandManager ISLAND = new DynamicIslandManager();

    @Override
    public void onInitializeClient() {
        CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                Identifier.of("dynamic_island", "rounded_rect"),
                VertexFormats.POSITION_TEXTURE_COLOR,
                AaShapeRenderer::setRoundedShader
        ));

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            if (MinecraftClient.getInstance().currentScreen == null) {
                ISLAND.render(context);
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenEvents.afterRender(screen).register((currentScreen, context, mouseX, mouseY, tickDelta) -> {
                    if (!(currentScreen instanceof DynamicIslandSettingsScreen)) {
                        ISLAND.render(context);
                    }
                })
        );
    }
}
```

## Manager State

```java
public final class DynamicIslandManager {
    private final DynamicIslandRenderer renderer = new DynamicIslandRenderer();
    private String title = "Dynamic Island";
    private float islandY = 8.0F;
    private float paddingW = 28.0F;
    private float textGap = 3.0F;
    private int blackOpacity = 255;
    private float width = 120.0F;
    private float height = 24.0F;

    public void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.textRenderer == null) {
            return;
        }

        TextRenderer text = client.textRenderer;
        String meta = client.getCurrentFps() + "fps";
        float targetWidth = text.getWidth(title) + text.getWidth(meta) + textGap + paddingW * 2.0F;
        width += (targetWidth - width) * 0.2F;

        float x = (client.getWindow().getScaledWidth() - width) * 0.5F;
        int color = ShapeRenderer.argb(blackOpacity, 0, 0, 0);
        renderer.render(context, x, islandY, width, height, color, title, meta, textGap);
    }

    public void setBlackOpacity(int value) {
        blackOpacity = ShapeRenderer.clamp(value, 0, 255);
    }
}
```

## Renderer

```java
final class DynamicIslandRenderer {
    void render(DrawContext context, float x, float y, float width, float height, int color,
                String title, String meta, float textGap) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer text = client.textRenderer;

        ShapeRenderer.flushGui(context);
        AaShapeRenderer.drawRoundedRect(context, x, y, width, height, height * 0.5F, color);
        ShapeRenderer.flushGui(context);

        context.enableScissor(
                (int) Math.floor(x),
                (int) Math.floor(y),
                (int) Math.ceil(x + width),
                (int) Math.ceil(y + height)
        );
        try {
            int textY = Math.round(y + (height - text.fontHeight) * 0.5F + 1.0F);
            int titleX = Math.round(x + 12.0F);
            context.drawText(text, title, titleX, textY, 0xFFFFFFFF, false);
            context.drawText(text, meta, Math.round(titleX + text.getWidth(title) + textGap), textY, 0xFFFFFFFF, false);
        } finally {
            context.disableScissor();
        }
    }
}
```

## Rounded Rect Shader

Fragment shader sketch:

```glsl
#version 150

uniform vec4 ColorModulator;
uniform vec2 RectSize;
uniform float Radius;
uniform float Padding;
uniform float Smoothness;

in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

float roundedSdf(vec2 point, vec2 size, float radius) {
    vec2 halfSize = size * 0.5;
    vec2 centered = point - halfSize;
    vec2 q = abs(centered) - halfSize + radius;
    return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

void main() {
    vec2 drawSize = RectSize + vec2(Padding * 2.0);
    vec2 point = texCoord0 * drawSize - vec2(Padding);
    float sdf = roundedSdf(point, RectSize, Radius);
    float alpha = 1.0 - smoothstep(0.0, max(Smoothness, fwidth(sdf)), sdf);
    vec4 color = vertexColor * ColorModulator;
    color.a *= alpha;
    if (color.a <= 0.001) {
        discard;
    }
    fragColor = color;
}
```

JSON shader metadata sketch:

```json
{
  "vertex": "dynamic_island:rounded_rect",
  "fragment": "dynamic_island:rounded_rect",
  "samplers": [],
  "uniforms": [
    { "name": "ModelViewMat", "type": "matrix4x4", "count": 16, "values": [1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1] },
    { "name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1] },
    { "name": "ColorModulator", "type": "float", "count": 4, "values": [1,1,1,1] },
    { "name": "RectSize", "type": "float", "count": 2, "values": [1,1] },
    { "name": "Radius", "type": "float", "count": 1, "values": [0] },
    { "name": "Padding", "type": "float", "count": 1, "values": [1] },
    { "name": "Smoothness", "type": "float", "count": 1, "values": [1] }
  ]
}
```

## Settings Screen Pattern

Use a small slider for black opacity:

```java
new MiniSlider(x, y, 224, 12, "Black Opacity", 0, 255, manager.getBlackOpacity(),
        value -> manager.setBlackOpacity(value.intValue()));
```

Keep labels short and prefer sliders for numeric visual tuning. Do not put long instructional text inside the settings screen.

## Validation Checklist

- `./gradlew.bat build`
- Shader resources are present in the jar.
- GUI scale 1, 2, and auto do not create jagged edges or text drift.
- Fullscreen/windowed switching does not black-screen.
- Loading screen and null-player states are guarded.
