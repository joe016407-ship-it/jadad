#!/bin/sh
# Compiles and tests the Minecraft-independent code. Needs JDK 21, Gson (GSON=path), Python 3 + Pillow, FFmpeg.
set -e
cd "$(dirname "$0")/.."
GSON=${GSON:-/usr/share/java/gson.jar}
OUT=$(mktemp -d)
S=src/main/java/dev/nebula/visuals
python3 test/fixtures.py "$OUT/fx"
javac -Xlint:all -d "$OUT/cls" -cp "$GSON" $S/config/*.java $S/layers/Layer.java $S/layers/LayerStack.java $S/sky/SkyShader.java \
  $S/render/ColorMath.java $S/presets/PresetStore.java $S/update/Versions.java $S/cosmetics/RibbonBuffer.java \
  $S/overlay/Animation.java $S/overlay/ImageDecoder.java $S/overlay/VideoDecoder.java \
  $S/hud/HudElementId.java $S/hud/HudPos.java $S/hud/Snapping.java $S/hud/CpsCounter.java test/CoreTest.java
java -Djava.awt.headless=true -cp "$OUT/cls:$GSON" CoreTest "$OUT/fx"
echo "fixtures and sky previews in $OUT/fx"
