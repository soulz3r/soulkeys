package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.List;

final class SoulKeysModeLineTest {
    private SoulKeysModeLineTest() { }

    static void run() {
        testComponentRegistryAndDefaults();
        testImmutableSnapshots();
        testThreeRegionConfiguration();
        testLegacyMigration();
        testBuiltInPresets();
        testActionsAndCustomization();
        testThreeSectionGeometry();
        testContextAndPrivacy();
    }

    private static void testComponentRegistryAndDefaults() {
        SoulKeysModeLine.Display display = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false, "Ln 4 · Col 12", "");
        check(SoulKeysModeLine.ComponentId.values().length == 12,
                "the component registry exposes the complete mode-line component set");
        check("RL".equals(display.label)
                        && "SK".equals(display.componentText(SoulKeysModeLine.ComponentId.BRAND))
                        && display.componentText(SoulKeysModeLine.ComponentId.STATUS).isEmpty(),
                "the engine indicator is compact and status is empty when nothing is happening");
        check("Ln 4 · Col 12".equals(
                        display.componentText(SoulKeysModeLine.ComponentId.POSITION)),
                "cursor position is exposed independently from the active mode");
        check(SoulKeysModeLine.ComponentId.PREFIX.key.equals("prefix")
                        && SoulKeysModeLine.ComponentId.MODIFIERS.key.equals("modifiers")
                        && SoulKeysModeLine.ComponentId.SEARCH.key.equals("search")
                        && SoulKeysModeLine.ComponentId.SELECTION.key.equals("selection")
                        && SoulKeysModeLine.ComponentId.CUSTOM_TEXT.key.equals("custom"),
                "all configurable components have stable identifiers");

        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.defaults();
        SoulKeysModeLine.Display configured = display.withConfiguration(config);
        check(configured.leftComponents().size() == 1
                        && configured.leftComponents().get(0).id
                                == SoulKeysModeLine.ComponentId.MODE,
                "default left region contains only the mode component");
        check(configured.centerComponents().isEmpty(),
                "default center region remains genuinely empty");
        check(config.isVisible(SoulKeysModeLine.ComponentId.PREFIX),
                "the prefix component is enabled so it can appear when a chord is pending");
        SoulKeysModeLine.Display pending = SoulKeysModeLine.describe(
                "readline", false, false, "C-x", false, false, "",
                false, false, false, "", "").withConfiguration(config);
        check(pending.centerComponents().size() == 1
                        && pending.centerComponents().get(0).id
                                == SoulKeysModeLine.ComponentId.PREFIX
                        && "C-x".equals(pending.centerComponents().get(0).value),
                "the default center remains empty until a prefix becomes active");
        check(configured.rightComponents().size() == 1
                        && configured.rightComponents().get(0).id
                                == SoulKeysModeLine.ComponentId.LANGUAGE,
                "default right region contains only the language control");
        check(!config.isVisible(SoulKeysModeLine.ComponentId.STATUS)
                        && !config.isVisible(SoulKeysModeLine.ComponentId.POSITION)
                        && "open_engine_settings".equals(
                                config.action(SoulKeysModeLine.ComponentId.MODE))
                        && "open_settings".equals(
                                config.action(SoulKeysModeLine.ComponentId.LANGUAGE))
                        && !java.util.Arrays.asList(SoulKeysModeLineConfig.actionIds())
                                .contains("none"),
                "all default visible components have real actions and no inert action is offered");
        boolean brandVisible = false;
        for (SoulKeysModeLine.Component component : configured.components()) {
            brandVisible |= component.id == SoulKeysModeLine.ComponentId.BRAND;
        }
        check(!brandVisible && !config.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && !config.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS),
                "the usable legacy brand mark remains hidden in the minimal default");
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
        check(immutable, "flattened component snapshots are immutable");

        boolean sectionImmutable = false;
        try {
            original.withConfiguration(SoulKeysModeLineConfig.defaults())
                    .leftComponents().clear();
        } catch (UnsupportedOperationException expected) {
            sectionImmutable = true;
        }
        check(sectionImmutable, "region snapshots are immutable");

        SoulKeysModeLine.Display updated = original.with(
                SoulKeysModeLine.ComponentId.STATUS, "SEARCH");
        check("SEARCH".equals(updated.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "SEARCH".equals(updated.hint)
                        && original.hint.isEmpty(),
                "copy-on-write updates keep compatibility aliases synchronized");
    }

    private static void testThreeRegionConfiguration() {
        SoulKeysModeLineConfig defaults = SoulKeysModeLineConfig.defaults();
        check(defaults.left().size() == 8
                        && defaults.center().size() == 2
                        && defaults.right().size() == 2,
                "the default component registry is partitioned into three real lists");

        SoulKeysModeLineConfig moved = defaults.moveTo(
                SoulKeysModeLine.ComponentId.POSITION,
                SoulKeysModeLineConfig.Region.CENTER);
        check(moved.region(SoulKeysModeLine.ComponentId.POSITION)
                        == SoulKeysModeLineConfig.Region.CENTER
                        && defaults.region(SoulKeysModeLine.ComponentId.POSITION)
                                == SoulKeysModeLineConfig.Region.RIGHT,
                "moving a component between regions does not mutate the prior configuration");

        SoulKeysModeLineConfig reordered = defaults
                .move(SoulKeysModeLine.ComponentId.STATUS, -1);
        check(reordered.left().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && reordered.left().get(1) == SoulKeysModeLine.ComponentId.MODE,
                "component order is independent within the selected region");

        SoulKeysModeLineConfig hidden = defaults
                .withVisibility(SoulKeysModeLine.ComponentId.MODE, false)
                .withVisibility(SoulKeysModeLine.ComponentId.POSITION, false);
        check(!hidden.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && !hidden.isVisible(SoulKeysModeLine.ComponentId.POSITION)
                        && hidden.isVisible(SoulKeysModeLine.ComponentId.LANGUAGE),
                "visibility is independent from region assignment and ordering");

        SoulKeysModeLineConfig restored = SoulKeysModeLineConfig.fromSections(
                "mode,status,mode", "suggestions", "position,language",
                "mode,language", 99, true, "hello", null);
        check(restored.left().get(0) == SoulKeysModeLine.ComponentId.MODE
                        && restored.left().get(1) == SoulKeysModeLine.ComponentId.STATUS
                        && restored.density() == 2
                        && restored.separators()
                        && "hello".equals(restored.customText()),
                "section parser removes duplicate component IDs and clamps density");
        check(restored.right().size() == 2
                        && restored.center().get(0) == SoulKeysModeLine.ComponentId.PREFIX
                        && restored.center().get(1) == SoulKeysModeLine.ComponentId.SUGGESTIONS
                        && restored.actionsStorage().contains("language:open_settings")
                        && restored.region(SoulKeysModeLine.ComponentId.PREFIX)
                                == SoulKeysModeLineConfig.Region.CENTER
                        && restored.region(SoulKeysModeLine.ComponentId.LANGUAGE)
                                == SoulKeysModeLineConfig.Region.RIGHT,
                "missing actions and component IDs are restored to safe defaults and semantic regions");
    }

    private static void testLegacyMigration() {
        SoulKeysModeLineConfig migrated = SoulKeysModeLineConfig.fromStorage(
                "brand,mode,status,detail,suggestions,position,language",
                "brand,mode,status,detail,suggestions,position,language", 1, 2);
        check(migrated.left().get(0) == SoulKeysModeLine.ComponentId.MODE
                        && migrated.left().get(1) == SoulKeysModeLine.ComponentId.STATUS
                        && migrated.center().size() == 2
                        && migrated.isVisible(SoulKeysModeLine.ComponentId.PREFIX)
                        && !migrated.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && migrated.right().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && migrated.right().get(1) == SoulKeysModeLine.ComponentId.LANGUAGE,
                "the old stock layout migrates to the new minimal three-region default");
        check(!migrated.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && !migrated.isVisible(SoulKeysModeLine.ComponentId.DETAIL)
                        && migrated.isVisible(SoulKeysModeLine.ComponentId.MODE),
                "legacy default branding and decorative details are no longer forced visible");
        check(!migrated.isVisible(SoulKeysModeLine.ComponentId.STATUS)
                        && !migrated.isVisible(SoulKeysModeLine.ComponentId.POSITION),
                "the previous stock status and position indicators migrate to the minimal profile");

        SoulKeysModeLineConfig customLegacy = SoulKeysModeLineConfig.fromStorage(
                "status,mode,detail,suggestions,position,language",
                "mode,language", 2, 0);
        check(customLegacy.left().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && customLegacy.left().get(1) == SoulKeysModeLine.ComponentId.MODE
                        && customLegacy.center().get(0)
                                == SoulKeysModeLine.ComponentId.PREFIX
                        && customLegacy.center().get(1)
                                == SoulKeysModeLine.ComponentId.SUGGESTIONS
                        && customLegacy.isVisible(SoulKeysModeLine.ComponentId.PREFIX)
                        && customLegacy.right().get(0)
                                == SoulKeysModeLine.ComponentId.POSITION,
                "custom legacy order is preserved while components are assigned to semantic regions");
    }

    private static void testBuiltInPresets() {
        check(SoulKeysModeLineConfig.presetIds().length == 6,
                "a small set of complete presets shares one renderer");
        SoulKeysModeLineConfig neovim =
                SoulKeysModeLineConfig.preset("neovim-classic");
        check(neovim.center().contains(SoulKeysModeLine.ComponentId.PREFIX)
                        && neovim.region(SoulKeysModeLine.ComponentId.PREFIX)
                                == SoulKeysModeLineConfig.Region.CENTER,
                "Neovim Classic places pending prefixes in the centered region");
        SoulKeysModeLineConfig bare = SoulKeysModeLineConfig.preset("bare");
        check(bare.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && bare.isVisible(SoulKeysModeLine.ComponentId.LANGUAGE)
                        && !bare.isVisible(SoulKeysModeLine.ComponentId.POSITION)
                        && bare.center().contains(SoulKeysModeLine.ComponentId.PREFIX)
                        && bare.right().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && bare.right().get(1) == SoulKeysModeLine.ComponentId.LANGUAGE,
                "Bare preset removes optional context without removing the keyboard picker");
        check(SoulKeysModeLineConfig.preset("soul-minimal").leftStorage()
                        .equals(SoulKeysModeLineConfig.defaults().leftStorage()),
                "Soul Minimal is the default configuration");
    }

    private static void testActionsAndCustomization() {
        check("open_settings".equals(
                        SoulKeysModeLineConfig.defaults().action(
                                SoulKeysModeLine.ComponentId.LANGUAGE))
                        && java.util.Arrays.asList(SoulKeysModeLineConfig.actionIds())
                                .contains("open_settings"),
                "language tap opens SoulKeys settings by default and that action is rebindable");
        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.defaults()
                .withAction(SoulKeysModeLine.ComponentId.MODE, "show_bindings")
                .withAction(SoulKeysModeLine.ComponentId.POSITION, "goto_line")
                .withCustomText("dev mode")
                .withVisibility(SoulKeysModeLine.ComponentId.CUSTOM_TEXT, true)
                .withSeparators(true);
        check("show_bindings".equals(
                        config.action(SoulKeysModeLine.ComponentId.MODE))
                        && "goto_line".equals(
                                config.action(SoulKeysModeLine.ComponentId.POSITION))
                        && config.separators()
                        && "dev mode".equals(config.customText())
                        && "dev mode".equals(SoulKeysModeLine.describe(
                                "readline", false, false, "", false, false, "",
                                false, false, false).withConfiguration(config)
                                .componentText(SoulKeysModeLine.ComponentId.CUSTOM_TEXT)),
                "components support independent tap actions, separators and custom labels");

        SoulKeysModeLineConfig restored = SoulKeysModeLineConfig.fromSections(
                config.leftStorage(), config.centerStorage(), config.rightStorage(),
                config.visibilityStorage(), config.density(), config.separators(),
                config.customText(), config.actionsStorage());
        check("show_bindings".equals(
                        restored.action(SoulKeysModeLine.ComponentId.MODE))
                        && restored.isVisible(SoulKeysModeLine.ComponentId.CUSTOM_TEXT)
                        && "dev mode".equals(restored.customText()),
                "all mode-line customization survives storage round trips");

        SoulKeysModeLineConfig invalidAction = config.withAction(
                SoulKeysModeLine.ComponentId.MODE, "execute_arbitrary_code");
        check(invalidAction == config,
                "unknown actions are rejected instead of becoming executable configuration");
    }

    private static void testThreeSectionGeometry() {
        SoulKeysModeLine.SectionLayout uneven =
                SoulKeysModeLine.layoutSections(5.0f, 295.0f,
                        80.0f, 42.0f, 30.0f, 6.0f);
        float centerPoint = uneven.centerLeft + uneven.centerWidth * 0.5f;
        check(Math.abs(centerPoint - 150.0f) < 0.001f,
                "center remains fixed at the midpoint despite unequal side content");
        check(5.0f + uneven.leftWidth <= uneven.centerLeft - 6.0f + 0.001f
                        && 295.0f - uneven.rightWidth
                                >= uneven.centerLeft + uneven.centerWidth + 6.0f - 0.001f,
                "three section lanes remain separated and never overlap");

        SoulKeysModeLine.SectionLayout sides =
                SoulKeysModeLine.layoutSections(5.0f, 295.0f,
                        80.0f, 0.0f, 30.0f, 6.0f);
        check(Math.abs(sides.leftWidth - 80.0f) < 0.001f
                        && Math.abs(sides.rightWidth - 30.0f) < 0.001f
                        && Math.abs(sides.centerWidth) < 0.001f,
                "empty center collapses while left and right remain edge anchored");

        SoulKeysModeLine.SectionLayout onlyLeft =
                SoulKeysModeLine.layoutSections(5.0f, 295.0f,
                        55.0f, 0.0f, 0.0f, 6.0f);
        check(Math.abs(onlyLeft.leftWidth - 55.0f) < 0.001f
                        && Math.abs(onlyLeft.rightWidth) < 0.001f,
                "a single populated section can use the available row without placeholders");
    }

    private static void testContextAndPrivacy() {
        SoulKeysModeLine.Display pending = SoulKeysModeLine.describe(
                "readline", false, false, "C-x", false, false, "",
                false, false, false, "Ln 2 · Col 3", "C-x C-f  ·  C-x u");
        check("C-X".equals(pending.componentText(SoulKeysModeLine.ComponentId.PREFIX))
                        && "PREFIX".equals(pending.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && "C-x C-f  ·  C-x u".equals(
                                pending.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS)),
                "pending prefixes and their suggestions are distinct display components");

        SoulKeysModeLine.Display searching = SoulKeysModeLine.describe(
                "emacs", false, false, "", true, true, "needle",
                false, false, false, "Ln 2 · Col 3", "HINTS");
        check("EM".equals(searching.label)
                        && "REVERSE".equals(searching.hint)
                        && "needle".equals(searching.componentText(SoulKeysModeLine.ComponentId.SEARCH)),
                "Emacs identity and reverse-search state are represented correctly");

        SoulKeysModeLine.Display modified = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                true, true, true, "Ln 2 · Col 3", "");
        check("CTRL+ALT".equals(
                        modified.componentText(SoulKeysModeLine.ComponentId.MODIFIERS))
                        && "MARK".equals(
                                modified.componentText(SoulKeysModeLine.ComponentId.SELECTION)),
                "modifier and selection components report their own live state");

        SoulKeysModeLine.Display restricted = SoulKeysModeLine.describe(
                "readline", false, true, "SECRET PREFIX", true, false, "SECRET SEARCH",
                true, true, true, "SECRET POSITION", "SECRET HINTS");
        check("PRIVATE".equals(restricted.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && restricted.componentText(SoulKeysModeLine.ComponentId.POSITION).isEmpty()
                        && restricted.componentText(SoulKeysModeLine.ComponentId.PREFIX).isEmpty()
                        && restricted.componentText(SoulKeysModeLine.ComponentId.SEARCH).isEmpty()
                        && restricted.componentText(SoulKeysModeLine.ComponentId.MODIFIERS).isEmpty()
                        && restricted.componentText(SoulKeysModeLine.ComponentId.SUGGESTIONS).isEmpty(),
                "restricted fields never expose editor content or position");

        SoulKeysModeLine.Display terminal = SoulKeysModeLine.describe(
                "vim", true, false, "", false, false, "",
                false, false, false, "HOST TEXT", "HOST HINTS");
        check("VIM".equals(terminal.label)
                        && "HOST".equals(terminal.componentText(SoulKeysModeLine.ComponentId.STATUS))
                        && terminal.componentText(SoulKeysModeLine.ComponentId.POSITION).isEmpty(),
                "terminal-owned editor state keeps Vim identity without reading host text");
    }
}
