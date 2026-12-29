package org.pocketworkstation.pckeyboard;

import java.util.Map;
import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysKeymapTest {
    static void runBody() {
            SoulKeysKeySequence sequence = new SoulKeysKeySequence();
            check(!sequence.hasPending() && "C-x".equals(sequence.candidate("C-x")),
                    "empty prefix state starts a standalone chord");
            sequence.begin("C-x", 100L);
            check(sequence.hasPending() && "C-x C-x".equals(sequence.candidate("C-x")),
                    "pending prefix composes the next chord");
            check(!sequence.expire(1600L, SoulKeysKeymap.PREFIX_TIMEOUT_MS),
                    "prefix remains active through the exact timeout boundary");
            check(sequence.expire(1601L, SoulKeysKeymap.PREFIX_TIMEOUT_MS)
                            && !sequence.hasPending(),
                    "prefix expires immediately after the timeout");
            sequence.begin("C-h", 2000L);
            sequence.cancel();
            check(!sequence.hasPending() && "C-c".equals(sequence.candidate("C-c")),
                    "C-g cancellation returns the sequence state to idle");
    
            check(SoulKeysKeymap.normalizeShortcut("C-x C-s") != null,
                    "multi-chord key sequences are accepted");
            check("C-x h".equals(SoulKeysKeymap.normalizeShortcut("C-X h")),
                    "unmodified suffix keys are allowed after a prefix");
            check(SoulKeysKeymap.normalizeShortcut("C-x C-s C-q C-r") == null,
                    "key sequences are limited to three chords");
            check(SoulKeysKeymap.normalizeShortcut("Ctrl-") == null,
                    "modifier-only shortcuts are rejected");
            check(SoulKeysKeymap.normalizeShortcut("C-C-x") == null
                            && SoulKeysKeymap.normalizeShortcut("M-M-x") == null,
                    "duplicate modifiers are rejected");
            check("M-\uD801\uDC28".equals(
                            SoulKeysKeymap.normalizeShortcut("Meta-\uD801\uDC28")),
                    "custom keymaps preserve supplementary Unicode key names");
            check(SoulKeysKeymap.chord(false, true, "\uD801\uDC28") != null
                            && SoulKeysKeymap.chord(true, false, null) == null,
                    "key chord normalization handles Unicode and null input safely");
            check(SoulKeysKeymap.normalizeCommand("ISearch-Backward") != null
                            && SoulKeysKeymap.commands().contains("isearch-forward"),
                    "command registration is independent and case-normalized");
            check(SoulKeysKeymap.resolve(true, null, "C-Backspace") != null
                            && SoulKeysKeymap.resolve(true, null, "C-h") == null,
                    "C-Backspace deletes while C-h remains available as a prefix");
            java.util.Map<String, String> prefixBindings =
                    new java.util.LinkedHashMap<String, String>();
            prefixBindings.put("C-c C-b", "backward-char");
            prefixBindings.put("C-h C-f", "forward-char");
            check(SoulKeysKeymap.isPrefix(true, prefixBindings, "C-c")
                            && SoulKeysKeymap.isPrefix(true, prefixBindings, "C-h"),
                    "C-c and C-h can begin user-defined multi-key sequences");
            check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x C-s") == null,
                    "independent multi-key bindings can share a prefix");
            check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x") != null,
                    "a prefix root cannot also be a complete command");
            check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-x C-x C-s") != null,
                    "a sequence cannot extend an existing complete binding");
            check(SoulKeysKeymap.bindingConflict(prefixBindings, "C-c C-b C-f") != null,
                    "a complete custom binding cannot also be a prefix");
            check(SoulKeysKeymap.DISABLED.equals(SoulKeysKeymap.resolve(true,
                            java.util.Collections.singletonMap("C-a", SoulKeysKeymap.DISABLED), "C-a")),
                    "a custom disabled binding overrides its built-in command");
            check("beginning-of-line".equals(
                    SoulKeysKeymap.resolve(true, null, "C-A")),
                    "default Readline bindings resolve case-insensitively");
            check("undo".equals(SoulKeysKeymap.resolve(true, null, "C-/"))
                            && "undo".equals(SoulKeysKeymap.resolve(true, null, "C-_"))
                            && "undo".equals(SoulKeysKeymap.resolve(true, null, "C-x u")),
                    "built-in undo shortcuts resolve to the opt-in host operation");
            check("redo".equals(SoulKeysKeymap.resolve(true,
                            java.util.Collections.singletonMap("C-x C-r", "redo"), "C-x C-r")),
                    "custom keymaps can select the opt-in redo operation");
            check("exchange-point-and-mark".equals(
                    SoulKeysKeymap.resolve(true, null, "C-x C-x")),
                    "prefix key sequences resolve to complete commands");
            check(SoulKeysKeymap.resolve(true, null, "C-x C-w") == null,
                    "unsupported Emacs write-file binding is not mislabelled as kill-region");
            check(SoulKeysKeymap.isPrefix(true, null, "C-x"),
                    "prefix resolver recognizes incomplete built-in sequences");
            check("rotate-yank".equals(
                    SoulKeysKeymap.resolve(true, null, "M-y")),
                    "kill-ring rotation has a default binding");
            check("kill-region".equals(SoulKeysKeymap.resolve(true, null, "C-w"))
                            && "copy-region".equals(SoulKeysKeymap.resolve(true, null, "M-w")),
                    "Emacs C-w and M-w operate on the active region");
            check("universal-argument".equals(SoulKeysKeymap.resolve(true, null, "C-u"))
                            && "negative-argument".equals(SoulKeysKeymap.resolve(true, null, "M--"))
                            && "digit-argument".equals(SoulKeysKeymap.resolve(true, null, "M-4")),
                    "Emacs numeric prefix arguments have their standard bindings");
            check("upcase-region".equals(SoulKeysKeymap.resolve(true, null, "C-x C-u"))
                            && "downcase-region".equals(SoulKeysKeymap.resolve(true, null, "C-x C-l"))
                            && "delete-blank-lines".equals(SoulKeysKeymap.resolve(true, null, "C-x C-o"))
                            && "transpose-lines".equals(SoulKeysKeymap.resolve(true, null, "C-x C-t")),
                    "common Emacs C-x editing commands resolve to implemented operations");
            check("goto-line".equals(SoulKeysKeymap.resolve(true, null, "M-g g"))
                            && "quoted-insert".equals(SoulKeysKeymap.resolve(true, null, "C-q"))
                            && "newline".equals(SoulKeysKeymap.resolve(true, null, "C-Enter")),
                    "Emacs extended navigation and insertion commands are registered");
            check("backward-paragraph".equals(SoulKeysKeymap.resolve(true, null, "M-{"))
                            && "forward-paragraph".equals(SoulKeysKeymap.resolve(true, null, "M-}"))
                            && "goto-line".equals(SoulKeysKeymap.resolve(true, null, "M-g n")),
                    "Emacs paragraph navigation and goto-line aliases are registered");
            check("describe-bindings".equals(SoulKeysKeymap.resolve(true, null, "C-h b"))
                            && SoulKeysKeymap.availableBindings(true, null, "C-h").contains("C-h b"),
                    "C-h b opens the active Emacs binding reference and appears in prefix hints");
            check("newline".equals(SoulKeysKeymap.resolve(true, null, "C-m"))
                            && "indent-tab".equals(SoulKeysKeymap.resolve(true, null, "C-Tab"))
                            && "indent-tab".equals(SoulKeysKeymap.resolve(true, null, "C-i")),
                    "Emacs control-byte and Android soft-key aliases resolve consistently");
            for (Map.Entry<String, String> binding : SoulKeysKeymap.defaultBindings().entrySet()) {
                check(SoulKeysKeymap.commands().contains(binding.getValue()),
                        "every built-in Emacs binding must resolve to a registered command: "
                                + binding.getKey());
            }
            String readlineHints = SoulKeysKeymap.availableBindings(
                    SoulKeysReadlineKeymap.defaultBindings(), null, "C-x");
            check(readlineHints.contains("C-x C-x"),
                    "mode-line completion hints can use the active Readline keymap");
            String nextBindings = SoulKeysKeymap.availableBindings(true, null, "C-x");
            check(nextBindings.contains("C-x C-x") && nextBindings.contains("C-x h")
                            && nextBindings.contains("C-x C-u"),
                    "prefix hints are generated from the same built-in keymap as command resolution");
            java.util.Map<String, String> customBindings =
                    new java.util.LinkedHashMap<String, String>();
            customBindings.put("C-b", "end-of-line");
            customBindings.put("M-q", "disabled");
            customBindings.put("C-x C-z", "yank");
            customBindings.put("C-x C-x", "disabled");
            String customPrefixHints = SoulKeysKeymap.availableBindings(
                    true, customBindings, "C-x");
            check(customPrefixHints.contains("C-x C-z")
                            && !customPrefixHints.contains("C-x C-x"),
                    "prefix hints reflect custom additions and hide explicitly disabled commands");
            check("end-of-line".equals(SoulKeysKeymap.resolve(true, customBindings, "C-b")),
                    "custom bindings override preset commands");
            check("disabled".equals(SoulKeysKeymap.resolve(true, customBindings, "M-q")),
                    "custom bindings can explicitly disable a preset");
            check("forward-word".equals(
                    SoulKeysKeymap.resolve(false,
                            java.util.Collections.singletonMap("M-f", "forward-word"), "M-f")),
                    "custom bindings also work with standard editing mode");
            check(SoulKeysKeymap.resolve(false, null, "C-a") == null,
                    "standard editing does not silently enable Emacs defaults");
            check(!SoulKeysKeymap.isValidBinding("C-x C-s", "save-file"),
                    "unknown editing actions cannot enter a keymap");
    
    
    }

    static void run() {
        runBody();
    }
}
