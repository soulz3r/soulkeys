package org.pocketworkstation.pckeyboard;

/**
 * Narrow compatibility boundary between the legacy touch renderer and the
 * platform-independent input controller.
 */
public final class SoulKeysSoftInputAdapter {
    private final SoulKeysInputController controller;
    private final int controlKeyCode;
    private final int altKeyCode;

    public SoulKeysSoftInputAdapter(SoulKeysInputController controller,
            int controlKeyCode, int altKeyCode) {
        if (controller == null) throw new IllegalArgumentException("controller");
        if (controlKeyCode == altKeyCode) {
            throw new IllegalArgumentException("Modifier key codes must be distinct");
        }
        this.controller = controller;
        this.controlKeyCode = controlKeyCode;
        this.altKeyCode = altKeyCode;
    }

    public SoulKeysInputController.Result onPress(
            int keyCode, String keyName, long eventTimeMs, long doubleTapTimeoutMs) {
        return controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                keyCode, keyName, 0, 0, eventTimeMs, modifierFor(keyCode),
                doubleTapTimeoutMs));
    }

    public SoulKeysInputController.Result onRepeat(
            int keyCode, String keyName, long eventTimeMs) {
        return controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                keyCode, keyName, 1, 0, eventTimeMs, modifierFor(keyCode), 0L));
    }

    public SoulKeysInputController.Result onRelease(
            int keyCode, String keyName, long eventTimeMs, long doubleTapTimeoutMs) {
        return controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.SOFT,
                keyCode, keyName, 0, 0, eventTimeMs, modifierFor(keyCode),
                doubleTapTimeoutMs));
    }

    public void cancel() {
        controller.cancel(SoulKeysInputController.Source.SOFT);
    }

    private int modifierFor(int keyCode) {
        if (keyCode == controlKeyCode) return SoulKeysInputController.MODIFIER_CONTROL;
        if (keyCode == altKeyCode) return SoulKeysInputController.MODIFIER_META;
        return SoulKeysInputController.MODIFIER_NONE;
    }
}
