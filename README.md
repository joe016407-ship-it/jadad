# Nebula Visuals

Client-side, cosmetic-only mod for Minecraft Java 1.21.11 on Fabric. Nothing is sent to the server.

**Status:** builds on GitHub Actions and passes an in-game smoke test (software rendering). Not yet tried on a real
graphics card, with Sodium or Iris, or on a multiplayer server.

## Get the JAR
Open **Actions**, pick the newest green **build** run, and download `nebula-visuals-jar` at the bottom (sign in to
GitHub). Unzip it; the file without `sources` in its name is the mod. Screenshots from the test are on the
`ci-screenshots` branch.

On a computer: install JDK 21 or newer, then run `./gradlew build`. The JAR is in `build/libs/`.

## Requirements and install
Minecraft 1.21.11, Fabric Loader 0.18.1+, Fabric API. Put both JARs in `mods/`.
ModMenu, Sodium and Iris are optional.

## Controls (rebind under Options > Controls)
| Key | Action |
|---|---|
| Right Shift | ClickGUI (in a world; on the title screen use Client) |
| F12 | Overlay editor |
| F10 | Hide or show overlays |
| F8 | Panic: vanilla visuals; press again to restore |
| K | Limo on or off (F5 to see it) |
| J | Limo: bounce or ride |

**Overlay editor:** drag to move, scroll to resize. A add, Del remove, PgUp/PgDn reorder, Tab next,
`[` `]` opacity, `+` `-` size, arrows nudge, L lock, H disable, Space pause, Ctrl+S save layout,
Ctrl+O load layout, Esc close.

**HUD editor** (ClickGUI sidebar): drag to move (snaps; hold Shift to skip), scroll to scale,
Shift+scroll for opacity, arrows nudge, G grid, R or right-click resets.

**ClickGUI:** click a card to expand it, `*` pins a favorite, type to search, drag the preview to rotate.

## Adding overlays
Press F12, then A, and pick a PNG, JPG, GIF, MP4 or WebM. Files placed in
`config/nebulavisuals/overlays/` are stored by name, so layouts stay portable.
MP4/WebM need `ffmpeg` on your PATH (silent, up to 300 frames at 15 fps, 480 px).

## Larp tab
Everything here is drawn on your screen only. **LARP MODE** turns all the showy effects on at once.

| Module | What it does |
|---|---|
| Limo | An original two-tone saloon. *Bounce*: your model hops on the hood, arms up. *Ride*: it sits inside and the car follows your walking. Your real position, speed and hitbox stay vanilla |
| Money Rain, Drip | falling notes; gold chain, shades, crown |
| Jump Rings, Hit Sparks | effects when you jump or hit something |
| Name and Skin | type a name, pick a 64x64 PNG skin. Only you see them; your account and what others see are unchanged |
| Glow Banner, Speedometer | caption text and a speed readout |

## Every option
| Module | Options (default) |
|---|---|
| Overlays (on) | max file size 25 MB, max decoded size 512 px, max frames 200 |
| Custom Sky (off) | style gradient/nebula/aurora/voronoi/storm/galaxy/caustic/billow (nebula); zenith, horizon and effect colours; stars 900; twinkle 0.5; speed 1; image (none); image opacity 0.6; overworld on; other sky dimensions on; excluded ids |
| Main Menu (on) | nebula image as background (off), "Vanilla menu" link (on) |
| Wings (off) | colour and opacity, size |
| Headwear (off) | flame horns (on) and colour, halo (off) and colour, cone (off) and colour |
| Ribbon Trail (off) | colour, ribbons 3, length 24, width 0.08 |
| Particle Trail (off) | colour, particles per tick 2 |
| Keystrokes, Keybinds, Active Modules, Armor, Info Bar (on), CPS (off) | scale and opacity in the HUD editor |
| Custom Fog (off) | colour (alpha = blend), distance 192 (only ever closer than vanilla) |
| Time Tint (off) | strength 0.12 |
| Vignette (off) | strength 0.4, colour |
| Interface | accent, corner radius 6, animations, open time 170 ms, toggle time 100 ms, grid |
| Update Check (off) | GitHub repo `owner/name`, Check now. Never downloads anything |

Each card has **Reset module**; the Config category has **Presets** and **Reset everything**.
A sample nebula image is at `overlays/nebula.png`; choose it under Custom Sky > Nebula image.
Text settings (excluded ids, repo) are filled from your clipboard when clicked.

## Compatibility
- No Sodium or Iris code is linked. One mixin, on the fog buffer writer.
- While an Iris shader pack is active the custom sky turns itself off.
- The sky also turns off underwater, in lava, and with Blindness or Darkness.
