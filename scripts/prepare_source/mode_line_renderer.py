"""Section-based, low-chrome mode-line renderer preparation."""

from .common import *


def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Inject a deterministic three-region renderer and component hit targets."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line component metadata")
    key_fields = """        public SoulKeysModeLine.Display soulKeysModeLineDisplay;
        public String[] soulKeysModeLineHitIds;
        public float[] soulKeysModeLineHitLefts;
        public float[] soulKeysModeLineHitRights;
"""
    if "soulKeysModeLineHitIds" in keyboard_source:
        fail("Mode-line hit metadata is already present in Keyboard.Key")
    keyboard_source = keyboard_source.replace(key_class_anchor, key_class_anchor + "\n" + key_fields)
    keyboard_path.write_text(keyboard_source, encoding="utf-8")

    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")
    draw_anchor = "    private void onBufferDraw(Canvas canvas) {"
    if source.count(draw_anchor) != 1:
        fail("Could not locate the keyboard renderer for the mode-line surface")

    helper = r'''
    private String fitSoulKeysModeLineText(String value, Paint paint, float maximumWidth) {
        if (value == null || value.length() == 0 || maximumWidth <= 0.0f) return "";
        if (paint.measureText(value) <= maximumWidth) return value;
        int points = value.codePointCount(0, value.length());
        while (points > 0) {
            int end = value.offsetByCodePoints(0, points);
            String candidate = value.substring(0, end) + "\u2026";
            if (paint.measureText(candidate) <= maximumWidth) return candidate;
            points--;
        }
        return "";
    }

    private Paint soulKeysModeLinePaint(
            SoulKeysModeLine.Component component, float unit, float scale,
            int accentColor, int hintColor, String theme) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(8.0f * unit * scale);
        paint.setTextAlign(Paint.Align.LEFT);
        switch (component.id) {
        case MODE:
            paint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(8.4f * unit * scale);
            break;
        case PREFIX:
            paint.setColor(accentColor);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            break;
        case MODIFIERS:
        case POSITION:
            paint.setColor(hintColor);
            paint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            paint.setTextSize(7.4f * unit * scale);
            break;
        case STATUS:
        case SEARCH:
        case SELECTION:
            paint.setColor(hintColor);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            break;
        case SUGGESTIONS:
        case DETAIL:
        case CUSTOM_TEXT:
        case BRAND:
        default:
            paint.setColor(hintColor);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            break;
        }
        return paint;
    }

    private float soulKeysModeLineNaturalWidth(
            SoulKeysModeLine.Component component, Paint paint, float unit, float scale) {
        if (component.id == SoulKeysModeLine.ComponentId.LANGUAGE) {
            return Math.max(42.0f * unit * scale,
                    12.0f * unit + paint.measureText(component.value));
        }
        float width = paint.measureText(component.value);
        if (component.id == SoulKeysModeLine.ComponentId.MODE) return Math.max(20.0f * unit, width);
        if (component.id == SoulKeysModeLine.ComponentId.STATUS
                || component.id == SoulKeysModeLine.ComponentId.PREFIX
                || component.id == SoulKeysModeLine.ComponentId.SELECTION) {
            return Math.max(16.0f * unit, width);
        }
        return Math.max(10.0f * unit, width);
    }

    private float soulKeysModeLineRegionNaturalWidth(
            java.util.List<SoulKeysModeLine.Component> components,
            float unit, float scale, int accentColor, int hintColor, String theme,
            boolean separators) {
        int count = 0;
        float width = 0.0f;
        for (SoulKeysModeLine.Component component : components) {
            if (component.id != SoulKeysModeLine.ComponentId.LANGUAGE
                    && (component.value == null || component.value.isEmpty())) continue;
            Paint paint = soulKeysModeLinePaint(
                    component, unit, scale, accentColor, hintColor, theme);
            width += soulKeysModeLineNaturalWidth(component, paint, unit, scale);
            count++;
        }
        if (count > 1) {
            width += (separators ? 8.0f : 6.0f) * unit * scale * (count - 1);
        }
        return width;
    }

    private void recordSoulKeysModeLineHit(
            Key key, SoulKeysModeLine.Component component, float left, float width,
            int hitOffsetX, String[] hitIds, float[] hitLefts, float[] hitRights,
            int[] hitCount) {
        if (width <= 0.5f || hitCount[0] >= hitIds.length) return;
        int target = hitCount[0]++;
        hitIds[target] = component.id.key;
        hitLefts[target] = key.x + hitOffsetX + left;
        hitRights[target] = key.x + hitOffsetX + left + width;
    }

    private void drawSoulKeysModeLineRegion(
            Canvas canvas, Key key, java.util.List<SoulKeysModeLine.Component> components,
            int region, float laneLeft, float laneWidth, float centerY, int hitOffsetX,
            float unit, float scale, int accentColor, int hintColor, String theme,
            String[] hitIds, float[] hitLefts, float[] hitRights, int[] hitCount,
            boolean separators) {
        java.util.ArrayList<SoulKeysModeLine.Component> visible =
                new java.util.ArrayList<SoulKeysModeLine.Component>();
        for (SoulKeysModeLine.Component component : components) {
            if (component.id == SoulKeysModeLine.ComponentId.LANGUAGE
                    || (component.value != null && !component.value.isEmpty())) {
                visible.add(component);
            }
        }
        if (visible.isEmpty() || laneWidth <= 0.0f) return;

        float requestedGap = (separators ? 8.0f : 6.0f) * unit * scale;
        float gap = visible.size() > 1
                ? Math.min(requestedGap, laneWidth / (visible.size() - 1) * 0.42f)
                : 0.0f;
        float gapsWidth = gap * (visible.size() - 1);
        float[] naturalWidths = new float[visible.size()];
        float naturalTextWidth = 0.0f;
        for (int i = 0; i < visible.size(); i++) {
            SoulKeysModeLine.Component component = visible.get(i);
            Paint paint = soulKeysModeLinePaint(
                    component, unit, scale, accentColor, hintColor, theme);
            naturalWidths[i] = soulKeysModeLineNaturalWidth(component, paint, unit, scale);
            naturalTextWidth += naturalWidths[i];
        }
        float compression = naturalTextWidth <= 0.0f ? 1.0f
                : Math.min(1.0f, Math.max(0.0f, laneWidth - gapsWidth) / naturalTextWidth);
        float totalWidth = gapsWidth;
        float[] widths = new float[visible.size()];
        for (int i = 0; i < visible.size(); i++) {
            widths[i] = naturalWidths[i] * compression;
            totalWidth += widths[i];
        }

        float cursorX = laneLeft;
        if (region == 1) {
            cursorX = laneLeft + Math.max(0.0f, (laneWidth - totalWidth) * 0.5f);
        } else if (region == 2) {
            cursorX = laneLeft + Math.max(0.0f, laneWidth - totalWidth);
        }

        canvas.save();
        canvas.clipRect(laneLeft, 0.0f, laneLeft + laneWidth, key.height);
        for (int i = 0; i < visible.size(); i++) {
            SoulKeysModeLine.Component component = visible.get(i);
            float width = widths[i];
            if (width <= 0.5f * unit) {
                cursorX += width + gap;
                continue;
            }
            if (component.id == SoulKeysModeLine.ComponentId.LANGUAGE) {
                recordSoulKeysModeLineHit(key, component, cursorX, width,
                        hitOffsetX, hitIds, hitLefts, hitRights, hitCount);
                float radius = Math.min(4.3f * unit * scale, width * 0.19f);
                float globeX = cursorX + radius + 1.5f * unit;
                Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                globePaint.setStyle(Paint.Style.STROKE);
                globePaint.setStrokeWidth(Math.max(1.0f, 0.9f * unit));
                globePaint.setColor(accentColor);
                canvas.drawCircle(globeX, centerY, radius, globePaint);
                canvas.drawOval(new RectF(globeX - radius * 0.42f, centerY - radius,
                        globeX + radius * 0.42f, centerY + radius), globePaint);
                canvas.drawLine(globeX - radius * 0.88f, centerY,
                        globeX + radius * 0.88f, centerY, globePaint);
                Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                languagePaint.setColor(hintColor);
                languagePaint.setTypeface(Typeface.create(
                        "sans-serif-medium", Typeface.BOLD));
                languagePaint.setTextSize(7.0f * unit * scale);
                float baseline = centerY
                        - (languagePaint.ascent() + languagePaint.descent()) * 0.5f;
                String fitted = fitSoulKeysModeLineText(component.value, languagePaint,
                        Math.max(0.0f, width - radius * 2.0f - 7.0f * unit));
                if (!fitted.isEmpty()) {
                    canvas.drawText(fitted, globeX + radius + 3.0f * unit,
                            baseline, languagePaint);
                }
            } else {
                Paint paint = soulKeysModeLinePaint(
                        component, unit, scale, accentColor, hintColor, theme);
                float baseline = centerY - (paint.ascent() + paint.descent()) * 0.5f;
                String fitted = fitSoulKeysModeLineText(component.value, paint, width);
                if (fitted.isEmpty()) {
                    cursorX += width + gap;
                    continue;
                }
                recordSoulKeysModeLineHit(key, component, cursorX, width,
                        hitOffsetX, hitIds, hitLefts, hitRights, hitCount);
                canvas.drawText(fitted, cursorX, baseline, paint);
            }

            if (separators && i + 1 < visible.size()) {
                Paint separatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                separatorPaint.setColor(Color.argb(80, Color.red(hintColor),
                        Color.green(hintColor), Color.blue(hintColor)));
                separatorPaint.setStrokeWidth(Math.max(1.0f, 0.6f * unit));
                float separatorX = cursorX + width + gap * 0.5f;
                canvas.drawLine(separatorX, centerY - 4.0f * unit,
                        separatorX, centerY + 4.0f * unit, separatorPaint);
            }
            cursorX += width + gap;
        }
        canvas.restore();
    }

    private void drawSoulKeysModeLine(
            Canvas canvas, Key key, int hitOffsetX, int accentColor, int hintColor,
            float density, String theme) {
        SoulKeysModeLine.Display display = key.soulKeysModeLineDisplay;
        if (display == null) return;
        float unit = Math.max(1.0f, density);
        float scale = display.density == 0 ? 0.90f
                : (display.density == 2 ? 1.10f : 1.0f);
        float centerY = key.height * 0.5f;
        float contentLeft = 5.0f * unit;
        float contentRight = Math.max(contentLeft, key.width - 5.0f * unit);
        float contentWidth = contentRight - contentLeft;
        float regionalGap = 6.0f * unit * scale;

        float leftNatural = soulKeysModeLineRegionNaturalWidth(
                display.leftComponents(), unit, scale, accentColor, hintColor,
                theme, display.separators());
        float centerNatural = soulKeysModeLineRegionNaturalWidth(
                display.centerComponents(), unit, scale, accentColor, hintColor,
                theme, display.separators());
        float rightNatural = soulKeysModeLineRegionNaturalWidth(
                display.rightComponents(), unit, scale, accentColor, hintColor,
                theme, display.separators());

        boolean hasLeft = leftNatural > 0.0f;
        boolean hasCenter = centerNatural > 0.0f;
        boolean hasRight = rightNatural > 0.0f;
        float sideLimit = hasCenter ? 0.36f : 0.48f;
        if (!hasCenter && hasLeft != hasRight) sideLimit = 0.90f;
        float leftWidth = hasLeft
                ? Math.min(leftNatural, contentWidth * sideLimit) : 0.0f;
        float rightWidth = hasRight
                ? Math.min(rightNatural, contentWidth * sideLimit) : 0.0f;

        float centerLeft = contentLeft + leftWidth;
        float centerRight = contentRight - rightWidth;
        if (hasCenter && hasLeft) centerLeft += regionalGap;
        if (hasCenter && hasRight) centerRight -= regionalGap;
        float centerWidth = Math.max(0.0f, centerRight - centerLeft);

        canvas.save();
        String[] hitIds = new String[display.components().size()];
        float[] hitLefts = new float[hitIds.length];
        float[] hitRights = new float[hitIds.length];
        int[] hitCount = new int[] {0};

        drawSoulKeysModeLineRegion(canvas, key, display.leftComponents(), 0,
                contentLeft, leftWidth, centerY, hitOffsetX, unit, scale,
                accentColor, hintColor, theme, hitIds, hitLefts, hitRights,
                hitCount, display.separators());
        drawSoulKeysModeLineRegion(canvas, key, display.centerComponents(), 1,
                centerLeft, centerWidth, centerY, hitOffsetX, unit, scale,
                accentColor, hintColor, theme, hitIds, hitLefts, hitRights,
                hitCount, display.separators());
        drawSoulKeysModeLineRegion(canvas, key, display.rightComponents(), 2,
                contentRight - rightWidth, rightWidth, centerY, hitOffsetX, unit, scale,
                accentColor, hintColor, theme, hitIds, hitLefts, hitRights,
                hitCount, display.separators());

        key.soulKeysModeLineHitIds = new String[hitCount[0]];
        key.soulKeysModeLineHitLefts = new float[hitCount[0]];
        key.soulKeysModeLineHitRights = new float[hitCount[0]];
        System.arraycopy(hitIds, 0, key.soulKeysModeLineHitIds, 0, hitCount[0]);
        System.arraycopy(hitLefts, 0, key.soulKeysModeLineHitLefts, 0, hitCount[0]);
        System.arraycopy(hitRights, 0, key.soulKeysModeLineHitRights, 0, hitCount[0]);
        canvas.restore();
    }


'''
    if "drawSoulKeysModeLineRegion" in source:
        fail("Section-based mode-line renderer is already present")
    source = source.replace(draw_anchor, helper + draw_anchor)
    color_anchor = "            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);"
    if source.count(color_anchor) != 1:
        fail("Could not locate the renderer key-label setup for the mode-line branch")
    branch = r'''
            if (key.codes != null && key.codes.length > 0
                    && key.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE) {
                drawSoulKeysModeLine(canvas, key, kbdPaddingLeft, soulAccentColor,
                        soulHintColor, soulDensity, soulTheme);
                canvas.restore();
                continue;
            }'''
    source = source.replace(color_anchor, color_anchor + "\n" + branch)
    path.write_text(source, encoding="utf-8")
