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
