"""Mode-line renderer preparation."""

from .common import *


def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Prepare the section-aware, independently tappable seventh-row renderer."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line component metadata")
    keyboard_source = keyboard_source.replace(
        key_class_anchor,
        key_class_anchor + "\n"
        + "        public SoulKeysModeLine.Display soulKeysModeLineDisplay;\n"
        + "        public SoulKeysModeLine.ComponentId soulKeysModeLineComponentId;\n"
        + "        public int soulKeysModeLinePressedSuggestionIndex = -1;\n"
    )
    keyboard_path.write_text(keyboard_source, encoding="utf-8")

    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")
    draw_anchor = "    private void onBufferDraw(Canvas canvas) {"
    if source.count(draw_anchor) != 1:
        fail("Could not locate the keyboard renderer for the mode-line surface")

    helper = r'''
    private void drawSoulKeysModeLineComponent(
            Canvas canvas, Key key, int paddingLeft, int paddingTop,
            int accentColor, int hintColor, float density, String theme) {
        boolean first = true;
        boolean last = true;
        boolean afterCurrent = false;
        boolean lastDrawn = true;
        float panelLeft = key.x;
        float panelTop = key.y;
        float panelRight = key.x + key.width;
        float panelBottom = key.y + key.height;
        if (mKeyboard != null) {
            for (Key candidate : mKeyboard.getKeys()) {
                if (candidate == key) {
                    afterCurrent = true;
                    continue;
                }
                if (candidate.soulKeysModeLineComponentId == null
                        || candidate.width <= 0 || candidate.height <= 0
                        || candidate.y != key.y) continue;
                if (afterCurrent) lastDrawn = false;
                if (candidate.x < key.x) first = false;
                if (candidate.x > key.x) last = false;
                panelLeft = Math.min(panelLeft, candidate.x);
                panelTop = Math.min(panelTop, candidate.y);
                panelRight = Math.max(panelRight, candidate.x + candidate.width);
                panelBottom = Math.max(panelBottom, candidate.y + candidate.height);
            }
        }
        SoulKeysModeLineKeyRenderer.draw(this, canvas, key, paddingLeft, paddingTop,
                accentColor, hintColor, density, theme, first, last, lastDrawn,
                panelLeft - key.x, panelTop - key.y,
                panelRight - key.x, panelBottom - key.y);
    }

'''
    source = source.replace(draw_anchor, helper + draw_anchor)
    render_branch_anchor = (
        "            final SoulKeysKeyStyleOverrides.Style soulKeyStyle =\n"
        "                    soulKeyStyleSnapshot.resolve(key);\n"
    )
    if source.count(render_branch_anchor) != 1:
        fail("Could not locate the per-key renderer entry for the mode-line branch")
    branch = r'''
            if (key.soulKeysModeLineComponentId != null) {
                if (key.width > 0 && key.height > 0) {
                    drawSoulKeysModeLineComponent(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                            soulAccentColor, soulHintColor, soulDensity, soulTheme);
                }
                continue;
            }'''
    source = source.replace(render_branch_anchor, branch + "\n" + render_branch_anchor)
    path.write_text(source, encoding="utf-8")
