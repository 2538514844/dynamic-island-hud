---
name: dynamic-island-authoring
description: Use this skill when designing, implementing, porting, or repairing a Minecraft/Fabric dynamic-island HUD, including animated top-center capsules, configurable black or glass backgrounds, clean anti-aliased rounded edges, event queues, container previews, and settings screens.
---

# Dynamic Island Authoring

## Overview

This skill guides Minecraft/Fabric dynamic-island work from visual spec to tested code. It prioritizes stable HUD behavior, readable layout math, and clean SDF-based rounded rendering instead of jagged triangle fans.

## Workflow

1. Identify the target environment.
   - Minecraft version, loader, mappings, GUI API, and whether the project already uses `DrawContext`, `MatrixStack`, custom shaders, or a client GUI framework.
   - For Fabric 1.21.x, expect `HudRenderCallback`, `ScreenEvents`, `DrawContext`, `ShaderProgram`, `VertexFormats`, and core shaders under `assets/<modid>/shaders/core/`.

2. Preserve behavior before changing visuals.
   - Keep keybinds, content queue semantics, existing notices, container previews, and settings persistence intact.
   - When replacing the renderer, keep the public manager/state API stable where possible.

3. Separate the island into four layers.
   - State: title, timed content, visibility, target width/height, animation alpha.
   - Layout: target dimensions, padding, text baseline, icon bounds, content slots.
   - Surface: black/SDF pill, glass composite, shadow, blur, or fallback.
   - Content: text, icons, item previews, module notices, progress states.

4. Use SDF for rounded edges.
   - Prefer a fragment shader rounded rectangle with `smoothstep` coverage.
   - Expand the draw quad by 1-2 logical pixels so the shader has space to fade the edge.
   - Use geometry rounded rectangles only as a fallback.

5. Choose one background mode deliberately.
   - Solid black: draw an SDF rounded rect with configurable alpha, no framebuffer copy.
   - Frosted glass: copy the current framebuffer, blur it, then composite through an SDF mask.
   - Liquid glass: copy the framebuffer, blur the center, and apply displacement only near the edge ring.

6. Validate in-game, not only with Gradle.
   - Run the build.
   - Check the shader files are packaged into the jar.
   - Test HUD and screen rendering, GUI scale changes, fullscreen/windowed switching, and loading screens.
   - If text or icons drift vertically, fix layout math separately from anti-aliasing.

## Implementation Rules

- Do not treat CSS as directly portable. Translate CSS ideas into Minecraft draw calls, framebuffer passes, and GLSL.
- Avoid black-screen-prone framebuffer work unless the visual effect truly needs it.
- Gate framebuffer resources across resize/fullscreen changes and fall back to a solid SDF surface on failure.
- Keep text rendering after the surface draw and inside a scissor region if content can overflow.
- Keep settings names concrete: `Island Y`, `Text Gap`, `Padding`, `Black Opacity`, `Blur Radius`, `Refraction Strength`.
- For black iOS-style islands, default to pure black with alpha `255`; expose alpha separately.

## Recommended File Shape

- `DynamicIslandClient`: keybinds, shader registration, HUD/screen render hooks.
- `DynamicIslandManager`: content queue, animation, settings, bounds calculation.
- `DynamicIslandRenderer`: surface draw, scissor, default content, content slots.
- `AaShapeRenderer`: SDF rounded-rect helper and fallback.
- `LiquidGlassRenderer`: optional framebuffer copy and glass composite.
- `IslandLayout`: width/height, clamps, constants.

## References

Read `references/fabric-1.21-example.md` when the user asks for a concrete example, starter implementation, shader sketch, or Fabric 1.21.x porting pattern.
