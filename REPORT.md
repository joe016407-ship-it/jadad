# Final report

## 1. Plan and references
- **Modules:** Overlays, Custom Sky, Main Menu, Wings, Headwear, Ribbon Trail, Particle Trail, six HUD
  elements, Fog, Time Tint, Vignette, Interface, Update Check.
- **Mappings:** Yarn 1.21.11+build.6, because its names could be checked on GitHub and Mojang's could not.
- **Mixins:** one (`FogRenderer` buffer writer). Everything else uses Fabric API events.
- **Compatibility:** no hard link to Sodium or Iris; Iris checked by reflection; ModMenu compile-only.
- **Performance:** cached text, cached sky colours refreshed 6 rows a frame, binary-search GIF timing,
  off-thread decoding, 4 texture uploads a frame.
- **References:** 12 larpclient.com pages (text), 6 screenshots, 3 videos. URLs of page images were
  found, but the images could not be opened from here; a complete crawl was not done.
- **Skipped as combat or advantage:** target HUD, hit effects and target rings, Kill Aura and similar
  keybind rows, staff list, ESP, fullbright, Freecam, fake-pay/rank/friends, name changer.

## 2. Left out
- **Held-item glow outline:** no working approach verified; vanilla's outline pass has no thickness control.
- **Motion blur:** needs a framebuffer post shader that could not be tested blind.
- **Emotes, pets, the car, 3D world menu, avatar catalogue:** out of scope.
- **Account switching:** the menu shows the account; switching would mean handling login tokens.
- **Gradle test task and Sodium/Iris runtime tests:** not done.

## 3. Build and tests
- **Gradle build: not run.** Minecraft and Fabric download hosts are blocked here.
- **Core tests: 70 pass** (`test/run.sh`): GIF disposal against Pillow, PNG/JPG, corrupt files, size caps,
  MP4/WebM through FFmpeg, config and preset rejection, layouts, snapping, versions, colour, trails.
- **Static checks:** 42 `net.minecraft` imports exist in Yarn; called method names were found in Yarn
  except `texturePath`; mixin target signature matches. Signatures of other calls are unchecked, so
  expect some compile errors on the first build.
- **Frame time: not measured.** Sky colour maths alone costs 0.5 to 2.4 ms for a 4,753-point dome on
  this machine; in game it is spread over frames. The 2 ms and 5 ms targets are unproven.

## 4. Match to references
| Reference | Match | Differences |
|---|---|---|
| Main menu | layout, hover pill, account chip, skin | flat 2D skin, no 3D model or cosmetics, no logo |
| Keystrokes, keybinds, info bar | same structure | keybinds lists this mod's keys only |
| Skies | gradient, nebula, aurora, voronoi, storm, galaxy, caustic | softer: coloured per vertex, no shader, no rain streaks |
| Trails | ribbons | less glow, no bloom |
| Wings, horns, halo, cone | own simple shapes | flat geometry, no textures |
| ClickGUI | sidebar, search, cards, favorites, preview | from your spec and site text; no ClickGUI screenshot was available |
| Glowing player, comparison shot | none | not implemented |

## 5. Unverified without launching
Everything that draws or takes input: screens, HUD, overlays, sky depth and clouds, wings and head
alignment, trails, fog, title-screen swap, file dialogs (macOS may refuse them off the main thread),
ModMenu, Sodium and Iris, the Java runtime having `java.desktop` and `java.net.http`, font loading.

## 6. Known issues and next steps
1. Run the GitHub build and fix compile errors.
2. Launch with and without Sodium and Iris; check the sky and wings first.
3. Measure frame time with F3 + 2.
4. Overlays use nearest filtering, so strong upscaling looks blocky.
5. HUD and screen drawing still allocate some objects each frame.
6. Change `authors` and `license` in `fabric.mod.json`.
