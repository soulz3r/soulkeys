package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import java.util.ArrayList;

/** Draws the actual mode-line keys in the shared keyboard appearance preview. */
final class SoulKeysThemePreviewModeLineRenderer {
    private final SoulKeysSettingsActivity host;

    SoulKeysThemePreviewModeLineRenderer(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void draw(SoulKeysThemePreviewView view, Canvas canvas, Keyboard keyboard,
            String theme, float density) {
        if (keyboard == null || keyboard.getKeys() == null) return;
        ArrayList<Keyboard.Key> visible = new ArrayList<>();
        int panelLeft = Integer.MAX_VALUE;
        int panelTop = Integer.MAX_VALUE;
        int panelRight = Integer.MIN_VALUE;
        int panelBottom = Integer.MIN_VALUE;
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.soulKeysModeLineComponentId == null
                    || key.soulKeysModeLineDisplay == null
                    || key.width <= 0 || key.height <= 0) continue;
            visible.add(key);
            panelLeft = Math.min(panelLeft, key.x);
            panelTop = Math.min(panelTop, key.y);
            panelRight = Math.max(panelRight, key.x + key.width);
            panelBottom = Math.max(panelBottom, key.y + key.height);
        }
        if (visible.isEmpty()) return;
        int lastDrawnIndex = visible.size() - 1;
        int accent = SoulKeysTheme.accent(theme);
        int hint = SoulKeysTheme.hint(theme, host.mutedColor());
        for (int i = 0; i < visible.size(); i++) {
            Keyboard.Key key = visible.get(i);
            SoulKeysModeLineKeyRenderer.draw(view, canvas, key, 0, 0,
                    accent, hint, density, theme,
                    key.x == panelLeft, key.x + key.width == panelRight,
                    i == lastDrawnIndex,
                    panelLeft - key.x, panelTop - key.y,
                    panelRight - key.x, panelBottom - key.y);
        }
    }
}
