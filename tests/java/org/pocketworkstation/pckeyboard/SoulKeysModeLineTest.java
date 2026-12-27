package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.List;

final class SoulKeysModeLineTest {
    private SoulKeysModeLineTest() { }

    static void run() {
        testStableComponentContract();
        testImmutableSnapshots();
        testContextAndPrivacy();
    }

    private static void testStableComponentContract() {
        SoulKeysModeLine.Display display = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false, "Ln 4 · Col 12", "");
        List<SoulKeysModeLine.Component> components = display.components();
        SoulKeysModeLine.ComponentId[] expected = {
            SoulKeysModeLine.ComponentId.BRAND,
            SoulKeysModeLine.ComponentId.MODE,
            SoulKeysModeLine.ComponentId.STATUS,
            SoulKeysModeLine.ComponentId.DETAIL,
            SoulKeysModeLine.ComponentId.SUGGESTIONS,
            SoulKeysModeLine.ComponentId.POSITION,
            SoulKeysModeLine.ComponentId.LANGUAGE
        };
        check(components.size() == expected.length,
                "mode line exposes the complete stable component set");
        for (int i = 0; i < expected.length; i++) {
            check(components.get(i).id == expected[i],
                    "mode-line component order must remain stable at index " + i);
            check(components.get(i).priority == expected[i].priority,
                    "component priority must come from its stable identity");
        }
        check(">_".equals(display.componentText(SoulKeysModeLine.ComponentId.BRAND))
                        && "READLINE".equals(display.componentText(SoulKeysModeLine.ComponentId.MODE))
                        && "READY".equals(display.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "Ln 4 · Col 12".equals(
                                display.componentText(SoulKeysModeLine.ComponentId.POSITION)),
                "renderer-facing component values reflect the active editor snapshot");
        check("language".equals(SoulKeysModeLine.ComponentId.LANGUAGE.key)
                        && SoulKeysModeLine.ComponentId.LANGUAGE.priority
                                > SoulKeysModeLine.ComponentId.POSITION.priority,
                "the fixed language control has a stable identity and highest layout priority");
    }

    private static void testImmutableSnapshots() {
        SoulKeysModeLine.Display original = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false);
        boolean immutable = false;
        try {
            original.components().clear();
        } catch (UnsupportedOperationException expected) {
            immutable = true;
        }
        check(immutable, "mode-line component snapshots cannot be modified by renderers");

        SoulKeysModeLine.Display statusUpdated = original.with(
                SoulKeysModeLine.ComponentId.STATUS, "SEARCH");
        check("SEARCH".equals(statusUpdated.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "SEARCH".equals(statusUpdated.hint)
                        && "READY".equals(original.hint),
                "copy-on-write component updates keep the compatibility alias synchronized");

        SoulKeysModeLine.Display updated = original.with(
                SoulKeysModeLine.ComponentId.LANGUAGE, "EN");
        check("EN".equals(updated.componentText(SoulKeysModeLine.ComponentId.LANGUAGE))
                        && original.componentText(SoulKeysModeLine.ComponentId.LANGUAGE).isEmpty(),
                "component updates create a new snapshot without mutating the previous one");
    }

    private static void testContextAndPrivacy() {
        SoulKeysModeLine.Display pending = SoulKeysModeLine.describe(
                "readline", false, false, "C-x", false, false, "",
                false, false, false, "Ln 2 · Col 3", "C-x C-f  ·  C-x u");
        check("C-X".equals(pending.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "C-x C-f  ·  C-x u".equals(
                                pending.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS))
                        && pending.componentText(SoulKeysModeLine.ComponentId.POSITION).isEmpty(),
                "pending commands prioritize actionable prefix hints over cursor position");

        SoulKeysModeLine.Display restricted = SoulKeysModeLine.describe(
                "readline", false, true, "", false, false, "",
                false, false, false, "SECRET POSITION", "SECRET HINTS");
        check("PRIVATE".equals(restricted.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "PROTECTED".equals(
                                restricted.componentText(SoulKeysModeLine.ComponentId.DETAIL))
                        && restricted.componentText(SoulKeysModeLine.ComponentId.POSITION).isEmpty()
                        && restricted.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS).isEmpty(),
                "restricted fields never expose editor position or command suggestions");

        SoulKeysModeLine.Display terminal = SoulKeysModeLine.describe(
                "readline", true, false, "", false, false, "",
                false, false, false, "HOST TEXT", "HOST HINTS");
        check("HOST".equals(terminal.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && terminal.componentText(SoulKeysModeLine.ComponentId.POSITION).isEmpty()
                        && terminal.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS).isEmpty(),
                "terminal-owned editor state does not leak into the mode line");
    }
}
