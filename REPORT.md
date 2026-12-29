# Final report

## 1. Plan and references
- **Modules:** Overlays, Custom Sky, Main Menu, Wings, Headwear, Ribbon Trail, Particle Trail, six HUD
  elements, Fog, Time Tint, Vignette, Interface, Update Check.
- **Mappings:** Yarn 1.21.11+build.6, because its names could be checked on GitHub and Mojang's could not.
- **Mixins:** five (fog, drawn text for the name, skin, ride pose, bounce arms). Everything else uses Fabric API events.
- **Compatibility:** no hard link to Sodium or Iris; Iris checked by reflection; ModMenu compile-only.
- **Performance:** cached text, cached sky colours refreshed 6 rows a frame, binary-search GIF timing,
  off-thread decoding, 4 texture uploads a frame.
- **References:** 12 larpclient.com pages (text), 6 screenshots, 3 videos. URLs of page images were
  found, but the images could not be opened from here; a complete crawl was not done.
- **Skipped as combat or advantage:** target HUD, hit effects and target rings, Kill Aura and similar
  keybind rows, staff list, ESP, fullbright, Freecam, fake-pay/rank/friends.

## 2. Left out
- **Held-item glow outline:** no working approach verified; vanilla's outline pass has no thickness control.
- **Motion blur:** needs a framebuffer post shader that could not be tested blind.
- **Emotes, pets, 3D world menu, avatar catalogue:** out of scope.
- **Account switching:** the menu shows the account; switching would mean handling login tokens.
- **Sodium/Iris runtime tests:** not done.
- **Added later at your request:** the Larp tab, including a local-only name and skin override and hit sparks.

## 3. Build and tests
- **Gradle build: passes** on GitHub Actions.
- **Core tests: 70 pass.**
- **In-game smoke test: passes.** The game starts, creates a world, opens each screen and takes screenshots.
- **Frame time: not measured.** The CI machine renders in software, so its 40 to 70 fps says nothing about yours.

## 4. Match to references
Original designs inspired by the videos (car, money, horns and flame, rings, billowing sky, glow caption).
No Larp Client assets, logos, or real car brand's badge or grille.

## 5. Not verified
Sodium, Iris, ModMenu, multiplayer, a real GPU, file dialogs, typing in settings, keybinds K and J, GIF and
video layers in game, jump rings in a screenshot.

## 6. Known issues and next steps
1. The limo has no collision or world lighting, and it can clip into walls.
2. The ride follows your walking speed; it cannot drive on its own.
3. Try it on your computer and measure frame time with F3 + 2.
4. Change `authors` and `license` in `fabric.mod.json`.
