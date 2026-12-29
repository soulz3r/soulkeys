package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysKeyIdentityTest {
    private SoulKeysKeyIdentityTest() { }

    static void run() {
        check("key:q".equals(SoulKeysKeyIdentity.fromLabel("q")),
                "ordinary letter IDs must remain readable");
        check("key:enter".equals(SoulKeysKeyIdentity.fromLabel("Enter")),
                "named key labels must remain readable");
        check("key:space".equals(SoulKeysKeyIdentity.fromLabel(" ")),
                "space labels must map to one stable identity");
        check("key:space".equals(SoulKeysKeyIdentity.fromLabel("Space")),
                "the named Space key must use the space identity");
        check("key:unknown".equals(SoulKeysKeyIdentity.fromLabel("")),
                "empty labels must not become the Space key");
        check("key:code--1".equals(SoulKeysKeyIdentity.fromLabel("code:-1")),
                "icon-only key targets must accept an explicit primary key code");
        check("key:unknown".equals(SoulKeysKeyIdentity.fromLabel("code:not-a-number")),
                "invalid key-code targets must be rejected safely");
        check(!SoulKeysKeyIdentity.fromCode(-1).equals(SoulKeysKeyIdentity.fromCode(-2)),
                "different icon-only key codes must not collide");

        check("letter".equals(SoulKeysKeyIdentity.classForLabel("q")),
                "individual Q overrides must inherit the letter class");
        check("symbol".equals(SoulKeysKeyIdentity.classForLabel("@")),
                "individual punctuation overrides must inherit the symbol class");
        check("action".equals(SoulKeysKeyIdentity.classForLabel("Enter")),
                "Enter overrides must inherit the action class");
        check("action".equals(SoulKeysKeyIdentity.classForLabel("⌫"))
                        && "action".equals(SoulKeysKeyIdentity.classForLabel("↵"))
                        && "action".equals(SoulKeysKeyIdentity.classForLabel("⏎")),
                "action glyphs must inherit the action class");
        check("space".equals(SoulKeysKeyIdentity.classForLabel("Space")),
                "Space overrides must inherit the space class");
        check("modifier".equals(SoulKeysKeyIdentity.classForLabel("Shift")),
                "Shift overrides must inherit the modifier class");
        check("utility".equals(SoulKeysKeyIdentity.classForLabel("Tab")),
                "Tab overrides must inherit the utility class");
        check(SoulKeysKeyIdentity.isFunctionClass("modifier")
                        && SoulKeysKeyIdentity.isFunctionClass("utility"),
                "modifier and utility keys must receive function-key styling");
        check(!SoulKeysKeyIdentity.isFunctionClass("letter")
                        && !SoulKeysKeyIdentity.isFunctionClass("symbol")
                        && !SoulKeysKeyIdentity.isFunctionClass("space")
                        && !SoulKeysKeyIdentity.isFunctionClass("action"),
                "printable, space and action keys must not receive utility tint");
        check(SoulKeysKeyIdentity.classForLabel("") == null,
                "an empty key label must not be mistaken for Space");
        check("space".equals(SoulKeysKeyIdentity.classForLabel(" ")),
                "a whitespace Space label must still infer the space class");
        check("letter".equals(SoulKeysKeyIdentity.classForLabel("code:113")),
                "primary character codes must infer their physical class");
        check("modifier".equals(SoulKeysKeyIdentity.classForLabel("code:-1")),
                "the Shift primary code must infer the modifier class");
        check("utility".equals(SoulKeysKeyIdentity.classForLabel("code:-2"))
                        && "utility".equals(SoulKeysKeyIdentity.classForLabel("code:0")),
                "unknown special primary codes must inherit the runtime utility class");
        check("action".equals(SoulKeysKeyIdentity.classForLabel("code:10")),
                "the Enter primary code must infer the action class");
        check("action".equals(SoulKeysKeyIdentity.classForLabel("code:13")),
                "the carriage-return primary code must infer the action class");
        check("action".equals(SoulKeysKeyIdentity.classForLabel("code:-5"))
                        && "action".equals(SoulKeysKeyIdentity.classForLabel("code:-112")),
                "icon-only Delete keys must inherit the action class");
        check("modifier".equals(SoulKeysKeyIdentity.classForLabel("code:-115"))
                        && "modifier".equals(SoulKeysKeyIdentity.classForLabel("code:-116"))
                        && "modifier".equals(SoulKeysKeyIdentity.classForLabel("Caps")),
                "Caps and lock keys must inherit the modifier class");
        check("utility".equals(SoulKeysKeyIdentity.classForLabel("code:-103"))
                        && "utility".equals(SoulKeysKeyIdentity.classForLabel("PgUp"))
                        && "utility".equals(SoulKeysKeyIdentity.classForLabel("Ins"))
                        && "utility".equals(SoulKeysKeyIdentity.classForLabel("◁")),
                "function, navigation and layer keys must inherit the utility class");
        check("symbol".equals(SoulKeysKeyIdentity.classForLabel("code:47"))
                        && "letter".equals(SoulKeysKeyIdentity.classForLabel("code:113")),
                "printable ASCII primary codes must retain their printable class");
        check(SoulKeysKeyIdentity.classForLabel("code:not-a-number") == null,
                "invalid primary codes must not invent a key class");
        check("q".equals(SoulKeysKeyIdentity.labelForCode(113))
                        && "1".equals(SoulKeysKeyIdentity.labelForCode(49))
                        && " ".equals(SoulKeysKeyIdentity.labelForCode(32)),
                "printable primary codes must resolve to their physical label fallback");
        check(SoulKeysKeyIdentity.labelForCode(10) == null
                        && SoulKeysKeyIdentity.labelForCode(-1) == null
                        && SoulKeysKeyIdentity.labelForCode(0) == null,
                "control and special primary codes must not invent printable labels");
        check("code:10".equals(SoulKeysKeyIdentity.sampleLabelForClass("action")),
                "action class sample must use the primary Enter code");
        check("code:-1".equals(SoulKeysKeyIdentity.sampleLabelForClass("modifier")),
                "modifier class sample must use the primary Shift code");
        check("@".equals(SoulKeysKeyIdentity.sampleLabelForClass("symbol"))
                        && "code:32".equals(SoulKeysKeyIdentity.sampleLabelForClass("space"))
                        && "Tab".equals(SoulKeysKeyIdentity.sampleLabelForClass("utility"))
                        && "q".equals(SoulKeysKeyIdentity.sampleLabelForClass("letter")),
                "each key class must open with a representative editable key sample");

        String[] symbols = {"@", "#", "$", "%", "^", "&", "*", ".", ",",
                "/", "\\", "-", "_", "+", "=", "[", "]", ";", "'", "`"};
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (String symbol : symbols) {
            String id = SoulKeysKeyIdentity.fromLabel(symbol);
            check(!"key:unknown".equals(id), "symbol keys need real identities");
            check(ids.add(id), "symbol labels must not collide: " + symbol);
        }

        String unicode = SoulKeysKeyIdentity.fromLabel("😊");
        check(!"key:unknown".equals(unicode),
                "supplementary Unicode labels must have stable identities");
        check(unicode.equals(SoulKeysKeyIdentity.fromLabel("😊")),
                "the same Unicode label must resolve deterministically");
        check(!unicode.equals(SoulKeysKeyIdentity.fromLabel("🚀")),
                "different supplementary Unicode labels must not collide");

        String longLabel = SoulKeysKeyIdentity.fromLabel("very-long-custom-label-with-many-characters");
        check(longLabel.length() <= 22,
                "long labels must use a bounded stable identity");
        check(!longLabel.equals(SoulKeysKeyIdentity.fromLabel("another-long-custom-label")),
                "different long labels must normally have different identities");
    }
}
