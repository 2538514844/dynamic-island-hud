# Dynamic Island HUD

Fabric client mod for Minecraft 1.21.1.

## Features

- Top-center Dynamic Island HUD with a liquid-glass card style.
- Satin-powered regional post-effect blur behind the island.
- Skija-powered off-screen rendering for anti-aliased island shapes and text.
- Smooth Eris-style width, height, and show/hide animation.
- Priority-based island content queue with timed info/success/warning notices.
- Chest, furnace, smoker, blast furnace, and brewing stand previews in the island.
- Press `J` to show the current player's name as an island notice.
- Press `O` to collapse or expand the island from the top edge of the screen.
- Press `N` to open the built-in settings screen.

## Bundled Libraries

The built jar bundles these client libraries through Fabric Jar-in-Jar:

- owo-lib `0.12.15+1.21`
- Satin API `2.0.0`
- Skija `0.143.13` for Windows x64

Skija is currently bundled as the Windows x64 native artifact because this
build targets the current development machine. Add the matching Skija artifact
for other operating systems before distributing cross-platform builds.

You still need Fabric API for Minecraft 1.21.1 in the mods folder.

## Build

```powershell
.\build-one-click.bat
```

The built jar will be in `build/libs/`.

## Attribution

The Dynamic Island behavior was ported from Jon_awa's MIT-licensed
`DynamicIsland-System-for-mc-hacked-client` concept and adapted for Fabric
1.21.1.
