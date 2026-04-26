# Dynamic Island HUD

Fabric client mod for Minecraft 1.21.1.

## Features

- Top-center Dynamic Island HUD with a solid pure-black card style.
- Adjustable black background opacity from the built-in settings screen.
- GPU SDF rounded-rectangle rendering for anti-aliased island and GUI shapes.
- Smooth Eris-style width, height, and show/hide animation.
- Priority-based island content queue with timed info/success/warning notices.
- Chest, furnace, smoker, blast furnace, and brewing stand previews in the island.
- Press `J` to show the current player's name as an island notice.
- Press `O` to collapse or expand the island from the top edge of the screen.
- Press `N` to open the built-in settings screen.

## Bundled Libraries

The built jar bundles these client libraries through Fabric Jar-in-Jar:

- owo-lib `0.12.15+1.21`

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

The previous liquid-glass branch kept its shader translation in the codebase,
but this branch renders the island as a solid black SDF-rounded surface by
default.
