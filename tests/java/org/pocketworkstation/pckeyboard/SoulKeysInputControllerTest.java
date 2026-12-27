package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysInputControllerTest {
    private static void testSoulKeysInputState() {
        final long timeout = 300L;
        SoulKeysInputState state = new SoulKeysInputState();

        state.modifierPressed(SoulKeysInputState.CONTROL, 1000L);
        check(state.isControlActive(),
                "a physically held Ctrl modifier must be active");
        state.modifierReleased(SoulKeysInputState.CONTROL, 1100L, timeout);
        check(state.isControlActive(),
                "one Ctrl tap must enable a one-shot modifier");
        SoulKeysEmacsEngine tapEngine = new SoulKeysEmacsEngine();
        SoulKeysEmacsEngine.Dispatch tapDispatch = tapEngine.dispatch(
                true, null, state.isControlActive(), false, "f", 50L);
        check(tapDispatch.status == SoulKeysEmacsEngine.Status.COMMAND
                        && "forward-char".equals(tapDispatch.command),
                "a latched touch Ctrl must reach the same Emacs command resolver");

        state.modifierPressed(SoulKeysInputState.CONTROL, 1401L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 1500L, timeout);
        check(!state.isControlActive(),
                "a slow second Ctrl tap must cancel one-shot Ctrl like Shift");

        state.modifierPressed(SoulKeysInputState.CONTROL, 2000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 2200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2600L, timeout);
        check(state.isControlActive() && state.isControlLocked(),
                "a quick second Ctrl key-down must expose the persistent lock state");
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(state.isControlActive(),
                "locked Ctrl must survive ordinary key presses");
        state.modifierPressed(SoulKeysInputState.CONTROL, 2700L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 2800L, timeout);
        check(!state.isControlActive() && !state.isControlLocked(),
                "tapping locked Ctrl must clear its persistent lock state");

        state.modifierPressed(SoulKeysInputState.META, 3000L);
        state.modifierReleased(SoulKeysInputState.META, 3100L, timeout);
        check(state.isMetaActive(), "one Alt tap must enable one-shot Alt");
        state.modifierPressed(SoulKeysInputState.META, 3401L);
        state.modifierReleased(SoulKeysInputState.META, 3500L, timeout);
        check(!state.isMetaActive(),
                "a slow second Alt tap must cancel one-shot Alt like Shift");

        state.modifierPressed(SoulKeysInputState.META, 4000L);
        state.modifierReleased(SoulKeysInputState.META, 4100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 4200L);
        state.modifierReleased(SoulKeysInputState.META, 4300L, timeout);
        check(state.isMetaActive() && state.isMetaLocked(),
                "a quick second Alt tap must expose the persistent lock state");
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(state.isMetaActive(), "locked Alt must survive ordinary key presses");
        state.modifierPressed(SoulKeysInputState.META, 4600L);
        state.modifierReleased(SoulKeysInputState.META, 4700L, timeout);
        check(!state.isMetaActive() && !state.isMetaLocked(),
                "tapping locked Alt must clear its persistent lock state");

        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.otherKeyPressed();
        check(state.isControlActive(),
                "a held Ctrl chord must remain active while its key is down");
        state.modifierReleased(SoulKeysInputState.CONTROL, 5000L, timeout);
        check(!state.isControlActive(),
                "a held Ctrl chord must not become latched after release");

        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.modifierPressed(SoulKeysInputState.META);
        state.otherKeyPressed();
        check(state.isControlActive() && state.isMetaActive(),
                "Ctrl and Alt must support a combined held chord");
        state.modifierReleased(SoulKeysInputState.CONTROL, 5100L, timeout);
        state.modifierReleased(SoulKeysInputState.META, 5100L, timeout);
        check(!state.isControlActive() && !state.isMetaActive(),
                "a combined held chord must clear both modifiers after release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 6000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 6100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 6200L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.CONTROL, 6300L, timeout);
        check(!state.isControlActive(),
                "using a one-shot Ctrl latch for a held chord must consume it on release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.META, 6400L);
        state.modifierReleased(SoulKeysInputState.META, 6500L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 6600L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.META, 6700L, timeout);
        check(!state.isMetaActive(),
                "using a one-shot Alt latch for a held chord must consume it on release");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 7000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 7200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7300L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 7400L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.CONTROL, 7500L, timeout);
        check(state.isControlActive(),
                "a locked Ctrl modifier must remain locked after a held chord");
        state.modifierPressed(SoulKeysInputState.CONTROL, 7600L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 7700L, timeout);
        check(!state.isControlActive(),
                "a locked Ctrl modifier must still unlock on a later tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.META, 7800L);
        state.modifierReleased(SoulKeysInputState.META, 7900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 8000L);
        state.modifierReleased(SoulKeysInputState.META, 8100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 8200L);
        state.otherKeyPressed();
        state.modifierReleased(SoulKeysInputState.META, 8300L, timeout);
        check(state.isMetaActive(),
                "a locked Alt modifier must remain locked after a held chord");
        state.modifierPressed(SoulKeysInputState.META, 8400L);
        state.modifierReleased(SoulKeysInputState.META, 8500L, timeout);
        check(!state.isMetaActive(),
                "a locked Alt modifier must still unlock on a later tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 8600L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 8700L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 8800L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 8900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9000L);
        state.modifierReleased(SoulKeysInputState.META, 9100L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9200L);
        state.modifierReleased(SoulKeysInputState.META, 9300L, timeout);
        state.cancelPending();
        check(state.isControlActive() && state.isMetaActive(),
                "pointer cancellation must preserve deliberate Ctrl and Alt locks");
        state.modifierPressed(SoulKeysInputState.CONTROL, 9400L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 9500L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 9600L);
        state.modifierReleased(SoulKeysInputState.META, 9700L, timeout);
        check(!state.isControlActive() && !state.isMetaActive(),
                "locked modifiers preserved through cancellation must still unlock on tap");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 9800L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 9900L, timeout);
        state.modifierPressed(SoulKeysInputState.META, 10000L);
        state.modifierReleased(SoulKeysInputState.META, 10100L, timeout);
        state.cancelPending();
        check(!state.isControlActive() && !state.isMetaActive(),
                "pointer cancellation must clear one-shot modifiers without locks");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL);
        state.modifierPressed(SoulKeysInputState.META);
        state.cancelPending();
        check(!state.isControlActive() && !state.isMetaActive(),
                "pointer cancellation must release physically held soft modifiers");

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 11000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 11100L, timeout);
        state.otherKeyPressed();
        state.consumeLatchedModifiers();
        check(!state.isControlActive(),
                "a consumed one-shot Ctrl tap must clear its latch");
        state.modifierPressed(SoulKeysInputState.CONTROL, 11200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 11300L, timeout);
        check(state.isControlActive(),
                "a consumed Ctrl tap must not count toward a later double tap");
        state.clearControlLatch();

        state.clear();
        state.modifierPressed(SoulKeysInputState.CONTROL, 12000L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 12100L, timeout);
        state.modifierPressed(SoulKeysInputState.CONTROL, 12200L);
        state.modifierReleased(SoulKeysInputState.CONTROL, 12300L, timeout);
        state.clearControlLatch();
        check(state.isControlActive(),
                "clearing a one-shot Ctrl latch must not clear a persistent lock");
        state.clear();
        check(!state.isControlActive() && !state.isMetaActive(),
                "cancelling the keyboard session must clear every modifier state");
    }

    private static void testNormalizedInputController() {
        SoulKeysInputController controller = new SoulKeysInputController();
        SoulKeysInputController.KeyEvent down = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 100L);
        SoulKeysInputController.Result first = controller.accept(down);
        check(first.accepted && first.firstDown && !first.repeated,
                "first soft key-down must be accepted exactly once");
        check(controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A"),
                "normalized soft key-down must enter the held-key set");

        SoulKeysInputController.KeyEvent repeat = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 1, 0, 150L);
        SoulKeysInputController.Result repeated = controller.accept(repeat);
        check(repeated.accepted && !repeated.firstDown && repeated.repeated,
                "repeated key-down must be distinguished from the initial press");

        SoulKeysInputController.KeyEvent up = new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 180L);
        SoulKeysInputController.Result released = controller.accept(up);
        check(released.accepted && released.released
                        && !controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A"),
                "key-up must release the matching source-specific key");

        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, 0, 200L));
        check(!controller.isHeld(SoulKeysInputController.Source.SOFT, 29, "A")
                        && controller.isHeld(SoulKeysInputController.Source.HARDWARE, 29, "A"),
                "soft and hardware keys with the same key identity must remain independently tracked");

        long beforeReset = controller.sessionId();
        controller.resetSession();
        check(controller.sessionId() == beforeReset + 1
                        && !controller.isHeld(SoulKeysInputController.Source.HARDWARE, 29, "A"),
                "new input session must clear all held keys and advance its generation");

        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                30, "B", 0, 0, 300L));
        controller.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.HARDWARE,
                0, "", 0, 0, 320L));
        check(!controller.isHeld(SoulKeysInputController.Source.HARDWARE, 30, "B"),
                "cancellation must clear held keys from every input source");

        boolean rejected = false;
        try {
            new SoulKeysInputController.KeyEvent(SoulKeysInputController.Action.DOWN,
                    SoulKeysInputController.Source.SOFT, 1, "A", -1, 0, 0L);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "negative repeat counts must be rejected");

        SoulKeysInputController lifecycle = new SoulKeysInputController();
        SoulKeysSoftInputAdapter soft = new SoulKeysSoftInputAdapter(lifecycle, -1001, -1002);
        soft.onPress(-1001, "Ctrl", 1000L, 350L);
        check(lifecycle.isControlActive(),
                "soft Ctrl down must enter the controller-owned modifier lifecycle");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                29, "A", 0, 0, 1010L));
        soft.onRelease(-1001, "Ctrl", 1020L, 350L);
        check(!lifecycle.isControlActive(),
                "a held Ctrl chord must not turn into a one-shot latch on release");

        soft.onPress(31, "X", 1500L, 350L);
        SoulKeysInputController.Result softRepeat = soft.onRepeat(31, "X", 1550L);
        check(softRepeat.accepted && softRepeat.repeated && !softRepeat.firstDown,
                "legacy renderer repeat callbacks must enter the same held-key lifecycle");
        soft.onRelease(31, "X", 1600L, 350L);

        soft.onPress(-1001, "Ctrl", 2000L, 350L);
        soft.onRelease(-1001, "Ctrl", 2010L, 350L);
        check(lifecycle.isControlActive() && !lifecycle.isControlLocked(),
                "one soft Ctrl tap must be latched but not shown as locked");
        soft.onPress(-1001, "Ctrl", 2100L, 350L);
        soft.onRelease(-1001, "Ctrl", 2200L, 350L);
        check(lifecycle.isControlLocked(),
                "a double-tapped soft Ctrl modifier must expose its lock state");
        soft.onPress(-1001, "Ctrl", 2300L, 350L);
        soft.onRelease(-1001, "Ctrl", 2400L, 350L);
        check(!lifecycle.isControlLocked(),
                "tapping the locked soft Ctrl key must clear its lock state");
        soft.onPress(-1001, "Ctrl", 2500L, 350L);
        soft.onRelease(-1001, "Ctrl", 2510L, 350L);
        check(lifecycle.isControlActive(),
                "a soft Ctrl tap must latch inside the shared controller");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.SOFT,
                30, "B", 0, 0, 2520L));
        lifecycle.consumeLatchedModifiers();
        check(!lifecycle.isControlActive(),
                "the controller must consume a one-shot modifier after the next key");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, SoulKeysInputController.META_CONTROL, 3000L));
        check(lifecycle.isControlActive(),
                "normalized hardware modifier metadata must activate Ctrl in the same state snapshot");
        soft.onPress(-1001, "Ctrl", 3005L, 350L);
        soft.cancel();
        check(lifecycle.isControlActive(),
                "cancelling touch input must not erase a still-held physical Ctrl modifier");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.HARDWARE,
                29, "A", 0, 0, 3010L));
        check(!lifecycle.isControlActive(),
                "hardware key-up metadata must release the normalized Ctrl state");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                31, "C", 0, SoulKeysInputController.META_ALT, 3100L));
        check(lifecycle.isMetaActive(),
                "normalized hardware Alt metadata must share the controller snapshot");
        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.SOFT,
                0, "cancel", 0, 0, 3110L));
        check(lifecycle.isMetaActive(),
                "a soft cancellation must not erase a physical Alt modifier");
        soft.onPress(-1001, "Ctrl", 3125L, 350L);
        soft.onRelease(-1001, "Ctrl", 3130L, 350L);
        check(lifecycle.isControlActive(),
                "soft Ctrl tap must remain independently latched beside physical Alt");

        lifecycle.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.CANCEL, SoulKeysInputController.Source.HARDWARE,
                0, "cancel", 0, 0, 3140L));
        check(!lifecycle.isMetaActive() && lifecycle.isControlActive(),
                "hardware cancellation must clear hardware Alt without clearing a soft Ctrl latch");

        lifecycle.resetSession();
        soft.onPress(-1002, "Alt", 4000L, 350L);
        soft.onRelease(-1002, "Alt", 4010L, 350L);
        check(lifecycle.isMetaActive(),
                "soft Alt tap must use the same controller-owned latch lifecycle");
        lifecycle.resetSession();
        check(!lifecycle.isMetaActive(),
                "session reset must clear locked and latched modifiers");
    }

    static void run() {
        testSoulKeysInputState();
        testNormalizedInputController();
    }
}
