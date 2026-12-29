package dev.nebula.visuals.layers;

import java.util.ArrayList;
import java.util.List;

/** Draw order is list order: the last layer is on top. */
public final class LayerStack {
    public static final int MAX_LAYERS = 64;
    public final List<Layer> layers = new ArrayList<>();

    /** Moves a layer up (+1) or down (-1) and returns its new index. */
    public int reorder(int index, int delta) {
        if (index < 0 || index >= layers.size()) return index;
        int to = Math.max(0, Math.min(layers.size() - 1, index + delta));
        layers.add(to, layers.remove(index));
        return to;
    }

    public void replaceWith(List<Layer> next) {
        layers.clear();
        layers.addAll(next);
    }
}
