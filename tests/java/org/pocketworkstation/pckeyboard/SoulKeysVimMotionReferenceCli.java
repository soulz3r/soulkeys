package org.pocketworkstation.pckeyboard;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Small CLI adapter used by scripts/test-vim-reference.py. */
public final class SoulKeysVimMotionReferenceCli {
    private SoulKeysVimMotionReferenceCli() {
    }

    public static void main(String[] args) {
        if (args == null || args.length != 5) {
            System.err.println("Expected: base64-text cursor motion count explicit-count");
            System.exit(2);
            return;
        }
        try {
            String text = new String(Base64.getDecoder().decode(args[0]),
                    StandardCharsets.UTF_8);
            int cursor = Integer.parseInt(args[1]);
            String motion = args[2];
            int count = Integer.parseInt(args[3]);
            boolean explicitCount = Boolean.parseBoolean(args[4]);
            if (cursor < 0 || cursor > text.length() || count < 1) {
                throw new IllegalArgumentException("Invalid cursor or count");
            }
            SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(
                    text, cursor, motion, count, -1, explicitCount);
            if (!move.supported) {
                System.out.println("UNSUPPORTED");
            } else if (!move.found) {
                System.out.println("NOT_FOUND");
            } else {
                System.out.println(move.target + "," + move.inclusive
                        + "," + move.linewise);
            }
        } catch (RuntimeException error) {
            System.err.println(error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage());
            System.exit(2);
        }
    }
}
