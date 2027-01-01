package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Regression tests for raw TYPE_NULL terminal control-byte encoding. */
final class SoulKeysTerminalForwarderTest {
    private SoulKeysTerminalForwarderTest() { }

    static void run() {
        check(String.valueOf((char) 1).equals(
                        SoulKeysTerminalForwarder.encode(true, false, "a")),
                "Ctrl+A must encode as the canonical control byte");
        check(String.valueOf(new char[] {(char) 27, (char) 5}).equals(
                        SoulKeysTerminalForwarder.encode(true, true, "e")),
                "Meta+Ctrl+E must preserve both modifiers in the terminal sequence");
        check(String.valueOf((char) 0).equals(
                        SoulKeysTerminalForwarder.encode(true, false, "Space")),
                "Ctrl+Space must encode as NUL");
        check(new String(new char[] {27, '[', '1', ';', '5', 'A'}).equals(
                        SoulKeysTerminalForwarder.encode(true, false, "Up")),
                "Ctrl+Up must use the modified cursor sequence");
        check(new String(new char[] {27, '[', '1', ';', '3', 'D'}).equals(
                        SoulKeysTerminalForwarder.encode(false, true, "Left")),
                "Meta+Left must use the modified cursor sequence");
        check(String.valueOf((char) 127).equals(
                        SoulKeysTerminalForwarder.encode(true, false, "Backspace")),
                "Ctrl+Backspace must preserve terminal delete semantics");
        check(SoulKeysTerminalForwarder.encode(false, false, "a") == null,
                "unmodified printable keys must use the normal text-input path");
        check(SoulKeysTerminalForwarder.encode(true, false, "😀") == null,
                "unsupported non-ASCII control chords must fail closed");
    }
}
