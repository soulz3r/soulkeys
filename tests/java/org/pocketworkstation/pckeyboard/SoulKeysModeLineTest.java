package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.List;

final class SoulKeysModeLineTest {
    private SoulKeysModeLineTest() { }

    static void run() {
        testStableComponentContract();
        testImmutableSnapshots();
        testContextAndPrivacy();
        testUserConfiguration();
        testPresetCatalog();
        testEveryPresetProducesVisibleContent();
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
            SoulKeysModeLine.ComponentId.ENGINE,
            SoulKeysModeLine.ComponentId.LAYOUT,
            SoulKeysModeLine.ComponentId.DETAIL,
            SoulKeysModeLine.ComponentId.SUGGESTIONS,
            SoulKeysModeLine.ComponentId.POSITION,
            SoulKeysModeLine.ComponentId.SELECTION,
            SoulKeysModeLine.ComponentId.SEARCH,
            SoulKeysModeLine.ComponentId.PREFIX,
            SoulKeysModeLine.ComponentId.MODIFIERS,
            SoulKeysModeLine.ComponentId.CUSTOM,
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
                        && "⌘".equals(display.componentText(SoulKeysModeLine.ComponentId.MODE))
                        && display.componentText(SoulKeysModeLine.ComponentId.STATUS).isEmpty()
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
                        && original.hint.isEmpty(),
                "copy-on-write component updates keep the compatibility alias synchronized");

        SoulKeysModeLine.Display customUpdated = original.with(
                SoulKeysModeLine.ComponentId.CUSTOM, "DEV · main");
        check("DEV · main".equals(customUpdated.componentText(
                        SoulKeysModeLine.ComponentId.CUSTOM)),
                "custom text is an independent configurable mode-line component");

        SoulKeysModeLine.Display updated = original.with(
                SoulKeysModeLine.ComponentId.LANGUAGE, "EN");
        check("EN".equals(updated.componentText(SoulKeysModeLine.ComponentId.LANGUAGE))
                        && original.componentText(SoulKeysModeLine.ComponentId.LANGUAGE).isEmpty(),
                "component updates create a new snapshot without mutating the previous one");
    }


    private static void testUserConfiguration() {
        SoulKeysModeLineConfig defaults = SoulKeysModeLineConfig.defaults();
        check(defaults.order().size() == 14
                        && defaults.order().get(13) == SoulKeysModeLine.ComponentId.LANGUAGE
                        && defaults.order().get(9) == SoulKeysModeLine.ComponentId.CUSTOM
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.ENGINE)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.LAYOUT)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.SELECTION)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.SEARCH)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.PREFIX)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.MODIFIERS)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.STATUS)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.LANGUAGE)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.CUSTOM),
                "default layout exposes live context without icons, READY state or language control");

        SoulKeysModeLineConfig reordered = defaults
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1)
                .move(SoulKeysModeLine.ComponentId.POSITION, -1);
        check(reordered.order().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && reordered.order().get(13) == SoulKeysModeLine.ComponentId.LANGUAGE,
                "component ordering is configurable while globe remains pinned");

        SoulKeysModeLineConfig customized = reordered
                .withVisibility(SoulKeysModeLine.ComponentId.BRAND, false)
                .withVisibility(SoulKeysModeLine.ComponentId.MODE, true)
                .withVisibility(SoulKeysModeLine.ComponentId.SUGGESTIONS, false)
                .withDensity(2)
                .withAlignment(2);
        check(!customized.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && !customized.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && customized.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && customized.density() == 2,
                "visibility and density are independently configurable");

        SoulKeysModeLine.Display configured = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false, "Ln 1 · Col 1", "")
                .withConfiguration(customized);
        check(configured.density == 2
                        && configured.component(SoulKeysModeLine.ComponentId.BRAND) == null
                        && configured.component(SoulKeysModeLine.ComponentId.SUGGESTIONS) == null
                        && configured.component(SoulKeysModeLine.ComponentId.LANGUAGE) != null
                        && configured.component(SoulKeysModeLine.ComponentId.LANGUAGE).value.isEmpty()
                        && configured.alignment == 2
                        && configured.components().get(0).id
                                == SoulKeysModeLine.ComponentId.POSITION,
                "display snapshot applies order and visibility while retaining the fixed globe");
        SoulKeysModeLine.Display languageVisible = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false, "", "")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .withConfiguration(defaults.withVisibility(
                        SoulKeysModeLine.ComponentId.LANGUAGE, true));
        check("EN".equals(languageVisible.componentText(
                        SoulKeysModeLine.ComponentId.LANGUAGE)),
                "enabling the language component reveals its label without controlling globe availability");

        SoulKeysModeLineConfig restored = SoulKeysModeLineConfig.fromStorage(
                "status,mode,status,invalid", "mode,language", 99);
        check(restored.order().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && restored.order().get(1) == SoulKeysModeLine.ComponentId.MODE
                        && restored.order().get(13) == SoulKeysModeLine.ComponentId.LANGUAGE
                        && restored.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && !restored.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && restored.density() == 2,
                "stored config removes duplicates, ignores unknown IDs and clamps density");


        SoulKeysModeLineConfig rightAligned = defaults.withAlignment(2);
        check(rightAligned.alignment() == 2
                        && defaults.alignment() == SoulKeysModeLineConfig.DEFAULT_ALIGNMENT,
                "row alignment is independently configurable without mutating the default snapshot");

        SoulKeysModeLineConfig hidden = defaults
                .withVisibility(SoulKeysModeLine.ComponentId.BRAND, false)
                .withVisibility(SoulKeysModeLine.ComponentId.MODE, false)
                .withVisibility(SoulKeysModeLine.ComponentId.STATUS, false)
                .withVisibility(SoulKeysModeLine.ComponentId.ENGINE, false)
                .withVisibility(SoulKeysModeLine.ComponentId.LAYOUT, false)
                .withVisibility(SoulKeysModeLine.ComponentId.DETAIL, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SUGGESTIONS, false)
                .withVisibility(SoulKeysModeLine.ComponentId.POSITION, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SELECTION, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SEARCH, false)
                .withVisibility(SoulKeysModeLine.ComponentId.PREFIX, false)
                .withVisibility(SoulKeysModeLine.ComponentId.MODIFIERS, false)
                .withVisibility(SoulKeysModeLine.ComponentId.CUSTOM, false)
                .withVisibility(SoulKeysModeLine.ComponentId.LANGUAGE, false);
        check(hidden.visibilityStorage().isEmpty(),
                "users can hide every component label while globe hit target remains independent");
    }

    private static void testPresetCatalog() {
        SoulKeysModeLinePresets.Preset[] presets = SoulKeysModeLinePresets.all();
        check(presets.length == 27, "mode line exposes the complete 27-preset catalogue");
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        java.util.HashSet<String> layouts = new java.util.HashSet<String>();
        for (SoulKeysModeLinePresets.Preset preset : presets) {
            check(ids.add(preset.id), "preset IDs are unique");
            check(preset.width >= 60 && preset.width <= 100
                            && preset.height >= 16 && preset.height <= 42
                            && preset.gap >= 0 && preset.gap <= 14
                            && preset.radius >= 0 && preset.radius <= 16
                            && preset.opacity >= 20 && preset.opacity <= 100,
                    "preset geometry stays within supported bounds");
            layouts.add(preset.order + "|" + preset.visible + "|" + preset.density
                    + "|" + preset.alignment + "|" + preset.width + "|" + preset.height
                    + "|" + preset.gap + "|" + preset.radius + "|" + preset.opacity);
        }
        check(layouts.size() >= 20, "presets contain distinct layouts and geometry");
        check(SoulKeysModeLinePresets.find("phosphor") != null
                        && SoulKeysModeLinePresets.find("developer-hud") != null
                        && SoulKeysModeLinePresets.find("command-flow") != null
                        && SoulKeysModeLinePresets.find("selection-focus") != null
                        && SoulKeysModeLinePresets.find("missing") == null,
                "preset lookup includes the new context-rich layouts and rejects unknown IDs");
    }

    private static void testEveryPresetProducesVisibleContent() {
        for (SoulKeysModeLinePresets.Preset preset : SoulKeysModeLinePresets.all()) {
            SoulKeysModeLineConfig config = SoulKeysModeLineConfig.fromStorage(
                    preset.order, preset.visible, preset.density, preset.alignment);
            SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                    "R", "SEARCH", "DETAIL", "Ln 12 · Col 4",
                    "C-x C-f  ·  C-x u")
                    .with(SoulKeysModeLine.ComponentId.ENGINE, "READLINE")
                    .with(SoulKeysModeLine.ComponentId.LAYOUT, "TERMINAL")
                    .with(SoulKeysModeLine.ComponentId.SELECTION, "MARK")
                    .with(SoulKeysModeLine.ComponentId.SEARCH, "SEARCH")
                    .with(SoulKeysModeLine.ComponentId.PREFIX, "C-x")
                    .with(SoulKeysModeLine.ComponentId.MODIFIERS, "CTRL")
                    .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                    .with(SoulKeysModeLine.ComponentId.CUSTOM, "DEV · main")
                    .withConfiguration(config);
            int renderable = 0;
            int previousOrderIndex = -1;
            for (SoulKeysModeLine.Component component : display.components()) {
                check(config.isVisible(component.id),
                        "preset " + preset.id + " must not render hidden component " + component.id);
                int orderIndex = config.order().indexOf(component.id);
                check(orderIndex > previousOrderIndex,
                        "preset " + preset.id + " must preserve its configured component order");
                previousOrderIndex = orderIndex;
                if (component.value != null && !component.value.isEmpty()) renderable++;
            }
            check(renderable > 0,
                    "preset " + preset.id + " must produce at least one visible component");
            check(preset.width >= 60 && preset.width <= 100
                            && preset.height >= 16 && preset.height <= 42
                            && preset.gap >= 0 && preset.gap <= 14
                            && preset.radius >= 0 && preset.radius <= 16
                            && preset.opacity >= 20 && preset.opacity <= 100,
                    "preset " + preset.id + " must use supported geometry values");
            check("none".equals(preset.animation) || "soft".equals(preset.animation)
                            || "pulse".equals(preset.animation) || "glow".equals(preset.animation)
                            || "breathe".equals(preset.animation) || "scan".equals(preset.animation)
                            || "orbit".equals(preset.animation) || "ripple".equals(preset.animation),
                    "preset " + preset.id + " must use a supported animation");
        }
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

        SoulKeysModeLine.Display standard = SoulKeysModeLine.describe(
                "default", false, false, "", false, false, "",
                false, false, false, "Ln 3 · Col 7", "");
        check(standard.hint.isEmpty() && standard.detail.isEmpty()
                        && "Ln 3 · Col 7".equals(standard.position),
                "Standard mode has no idle READY/HOST status and retains permitted cursor position");
        SoulKeysModeLine.Display standardPrivate = SoulKeysModeLine.describe(
                "default", false, true, "", false, false, "",
                false, false, false, "SECRET", "SECRET");
        check("PRIVATE".equals(standardPrivate.hint)
                        && "PROTECTED".equals(standardPrivate.detail)
                        && standardPrivate.position.isEmpty()
                        && standardPrivate.suggestions.isEmpty(),
                "Standard mode also protects restricted fields");
    }
}
