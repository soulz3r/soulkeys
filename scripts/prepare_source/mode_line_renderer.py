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
        + "        public int soulKeysModeLinePressedSuggestionMask = 0;\n"
        + "        public int soulKeysModeLineAcceptedSuggestionIndex = -1;\n"
        + "        public float soulKeysModeLineSuggestionAcceptProgress = 1.0f;\n"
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
    accessibility_helper = r'''    private static final int SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE = 0x534B0;
    private int mSoulKeysHoveredSuggestionSlot = -1;
    private int mSoulKeysAccessibilityFocusedSuggestionSlot = -1;
    private android.view.accessibility.AccessibilityNodeProvider
            mSoulKeysSuggestionAccessibilityProvider;

    private Key findSoulKeysSuggestionKey() {
        if (mKeyboard == null) return null;
        for (Key key : mKeyboard.getKeys()) {
            if (key.soulKeysModeLineComponentId
                    == SoulKeysModeLine.ComponentId.SUGGESTIONS
                    && key.width > 0 && key.height > 0) return key;
        }
        return null;
    }

    private boolean getSoulKeysSuggestionAccessibilityBounds(
            int slot, Rect bounds) {
        if (bounds == null || slot < 0
                || slot >= SoulKeysModeLineSuggestionSlots.SLOT_COUNT) return false;
        Key key = findSoulKeysSuggestionKey();
        if (key == null || key.soulKeysModeLineDisplay == null) return false;
        String encoded = key.soulKeysModeLineDisplay.componentText(
                SoulKeysModeLine.ComponentId.SUGGESTIONS);
        String[] values = SoulKeysModeLineSuggestionSlots.decode(encoded);
        if (!SoulKeysModeLineSuggestionSlots.isPopulated(values, slot)) return false;
        android.content.SharedPreferences preferences =
                android.preference.PreferenceManager.getDefaultSharedPreferences(getContext());
        float density = getResources().getDisplayMetrics().density;
        int padding = Math.max(0, Math.min(12, preferences.getInt(
                SoulKeysModeLinePresets.componentKey(
                        SoulKeysModeLine.ComponentId.SUGGESTIONS, "padding"), 0)));
        float inset = (5.0f + padding) * density;
        float gap = Math.max(0, Math.min(8, preferences.getInt(
                SoulKeysModeLinePresets.componentKey(
                        SoulKeysModeLine.ComponentId.SUGGESTIONS, "gap"), 1))) * density;
        float panelLeft = key.x + getPaddingLeft() + inset;
        float panelWidth = key.width - inset * 2.0f;
        float buttonWidth = SoulKeysModeLineSuggestionSlots.slotWidth(
                panelWidth, gap, values);
        float buttonLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, gap, values, slot);
        if (buttonWidth <= 0.0f || buttonLeft < 0.0f) return false;
        float top = key.y + getPaddingTop() + 1.5f * density;
        float bottom = key.y + getPaddingTop() + key.height - 1.5f * density;
        bounds.set((int) Math.floor(buttonLeft), (int) Math.floor(top),
                (int) Math.ceil(buttonLeft + buttonWidth), (int) Math.ceil(bottom));
        return bounds.width() > 0 && bounds.height() > 0;
    }

    private String getSoulKeysSuggestionAccessibilityDescription(int slot) {
        Key key = findSoulKeysSuggestionKey();
        if (key == null || key.soulKeysModeLineDisplay == null) return "";
        String encoded = key.soulKeysModeLineDisplay.componentText(
                SoulKeysModeLine.ComponentId.SUGGESTIONS);
        String[] values = SoulKeysModeLineSuggestionSlots.decode(encoded);
        if (!SoulKeysModeLineSuggestionSlots.isPopulated(values, slot)) return "";
        String role = slot == SoulKeysModeLineSuggestionSlots.HISTORY_INDEX
                ? "History completion"
                : (slot == SoulKeysModeLineSuggestionSlots.MAIN_INDEX
                        ? "Main word suggestion" : "Similar word suggestion");
        boolean command = "CMD".equals(key.soulKeysModeLineDisplay.componentText(
                SoulKeysModeLine.ComponentId.STATUS));
        return command
                ? "Editor command " + role + ": " + values[slot]
                        + ". Double-tap to run this command."
                : role + ": " + values[slot] + ". Double-tap to insert this text.";
    }

    private android.view.accessibility.AccessibilityNodeInfo
            createSoulKeysSuggestionAccessibilityNode(int slot) {
        Rect bounds = new Rect();
        if (!getSoulKeysSuggestionAccessibilityBounds(slot, bounds)) return null;
        android.view.accessibility.AccessibilityNodeInfo info =
                android.view.accessibility.AccessibilityNodeInfo.obtain();
        info.setSource(this, SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE + slot);
        info.setParent(this);
        info.setPackageName(getContext().getPackageName());
        info.setClassName(android.widget.Button.class.getName());
        info.setBoundsInParent(bounds);
        String description = getSoulKeysSuggestionAccessibilityDescription(slot);
        info.setText(description);
        info.setContentDescription(description);
        info.setEnabled(isEnabled());
        info.setVisibleToUser(true);
        info.setClickable(true);
        info.setFocusable(true);
        info.setAccessibilityFocused(mSoulKeysAccessibilityFocusedSuggestionSlot == slot);
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);
        if (mSoulKeysAccessibilityFocusedSuggestionSlot == slot) {
            info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS);
        }
        return info;
    }

    private void sendSoulKeysSuggestionAccessibilityEvent(int slot, int eventType) {
        if (slot < 0 || slot >= SoulKeysModeLineSuggestionSlots.SLOT_COUNT) return;
        String description = getSoulKeysSuggestionAccessibilityDescription(slot);
        if (description.isEmpty()) return;
        android.view.accessibility.AccessibilityEvent event =
                android.view.accessibility.AccessibilityEvent.obtain(eventType);
        event.setPackageName(getContext().getPackageName());
        event.setClassName(android.widget.Button.class.getName());
        event.setEnabled(isEnabled());
        event.setContentDescription(description);
        event.setSource(this, SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE + slot);
        sendAccessibilityEventUnchecked(event);
    }

    private boolean performSoulKeysSuggestionAccessibilityClick(int slot) {
        Rect bounds = new Rect();
        if (!getSoulKeysSuggestionAccessibilityBounds(slot, bounds)
                || mKeyboardActionListener == null) return false;
        Key key = findSoulKeysSuggestionKey();
        if (key == null || key.codes == null || key.codes.length == 0) return false;
        int code = key.getPrimaryCode();
        mKeyboardActionListener.onPress(code);
        mKeyboardActionListener.onKey(code, key.codes, bounds.centerX(), bounds.centerY());
        mKeyboardActionListener.onRelease(code);
        sendSoulKeysSuggestionAccessibilityEvent(slot,
                android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED);
        return true;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(
            android.view.accessibility.AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        for (int slot = 0; slot < SoulKeysModeLineSuggestionSlots.SLOT_COUNT; slot++) {
            Rect bounds = new Rect();
            if (getSoulKeysSuggestionAccessibilityBounds(slot, bounds)) {
                info.addChild(this, SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE + slot);
            }
        }
    }

    @Override
    public android.view.accessibility.AccessibilityNodeProvider getAccessibilityNodeProvider() {
        if (mSoulKeysSuggestionAccessibilityProvider == null) {
            mSoulKeysSuggestionAccessibilityProvider =
                    new android.view.accessibility.AccessibilityNodeProvider() {
                @Override
                public android.view.accessibility.AccessibilityNodeInfo
                        createAccessibilityNodeInfo(int virtualViewId) {
                    if (virtualViewId
                            == android.view.accessibility.AccessibilityNodeProvider.HOST_VIEW_ID) {
                        android.view.accessibility.AccessibilityNodeInfo host =
                                android.view.accessibility.AccessibilityNodeInfo.obtain(
                                        LatinKeyboardBaseView.this);
                        LatinKeyboardBaseView.this.onInitializeAccessibilityNodeInfo(host);
                        return host;
                    }
                    int slot = virtualViewId - SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE;
                    return createSoulKeysSuggestionAccessibilityNode(slot);
                }

                @Override
                public boolean performAction(int virtualViewId, int action,
                        android.os.Bundle arguments) {
                    int slot = virtualViewId - SOULKEYS_SUGGESTION_ACCESSIBILITY_BASE;
                    if (slot < 0 || slot >= SoulKeysModeLineSuggestionSlots.SLOT_COUNT) {
                        return false;
                    }
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) {
                        return performSoulKeysSuggestionAccessibilityClick(slot);
                    }
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) {
                        if (mSoulKeysAccessibilityFocusedSuggestionSlot == slot) return false;
                        int previous = mSoulKeysAccessibilityFocusedSuggestionSlot;
                        mSoulKeysAccessibilityFocusedSuggestionSlot = slot;
                        if (previous >= 0) sendSoulKeysSuggestionAccessibilityEvent(
                                previous, android.view.accessibility.AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                        sendSoulKeysSuggestionAccessibilityEvent(
                                slot, android.view.accessibility.AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
                        return true;
                    }
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS
                            && mSoulKeysAccessibilityFocusedSuggestionSlot == slot) {
                        mSoulKeysAccessibilityFocusedSuggestionSlot = -1;
                        sendSoulKeysSuggestionAccessibilityEvent(
                                slot, android.view.accessibility.AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                        return true;
                    }
                    return false;
                }

                @Override
                public android.view.accessibility.AccessibilityNodeInfo findFocus(int focus) {
                    if (focus != android.view.accessibility.AccessibilityNodeInfo.FOCUS_ACCESSIBILITY
                            || mSoulKeysAccessibilityFocusedSuggestionSlot < 0) return null;
                    return createSoulKeysSuggestionAccessibilityNode(
                            mSoulKeysAccessibilityFocusedSuggestionSlot);
                }
            };
            // The framework may re-enter this getter while updating accessibility importance.
            // Cache the provider first so that re-entry returns it instead of recursing.
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        return mSoulKeysSuggestionAccessibilityProvider;
    }

    private int findSoulKeysSuggestionAccessibilitySlotAt(float x, float y) {
        for (int slot = 0; slot < SoulKeysModeLineSuggestionSlots.SLOT_COUNT; slot++) {
            Rect bounds = new Rect();
            if (getSoulKeysSuggestionAccessibilityBounds(slot, bounds)
                    && bounds.contains((int) x, (int) y)) return slot;
        }
        return -1;
    }

    private boolean isSoulKeysTouchExplorationEnabled() {
        android.view.accessibility.AccessibilityManager manager =
                (android.view.accessibility.AccessibilityManager) getContext()
                        .getSystemService(android.content.Context.ACCESSIBILITY_SERVICE);
        return manager != null && manager.isTouchExplorationEnabled();
    }

    @Override
    public boolean dispatchHoverEvent(android.view.MotionEvent event) {
        if (!isSoulKeysTouchExplorationEnabled()) return super.dispatchHoverEvent(event);
        int action = event.getActionMasked();
        int next = action == android.view.MotionEvent.ACTION_HOVER_EXIT
                ? -1 : findSoulKeysSuggestionAccessibilitySlotAt(event.getX(), event.getY());
        int previous = mSoulKeysHoveredSuggestionSlot;
        if (previous != next) {
            if (previous >= 0) sendSoulKeysSuggestionAccessibilityEvent(previous,
                    android.view.accessibility.AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
            mSoulKeysHoveredSuggestionSlot = next;
            if (next >= 0) sendSoulKeysSuggestionAccessibilityEvent(next,
                    android.view.accessibility.AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
        }
        if (previous >= 0 || next >= 0) return true;
        return super.dispatchHoverEvent(event);
    }
'''
    source = source.replace(draw_anchor, accessibility_helper + draw_anchor)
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
