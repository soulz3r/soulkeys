package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.List;

final class SoulKeysModeLineTest {
    private SoulKeysModeLineTest() { }

    static void run() {
        testStableComponentContract();
        testModeLineSuggestionsAreDisabled();
        testProfileMigration();
        testRowGeometry();
        testTopRowKeyOrder();
        testImmutableSnapshots();
        testContextAndPrivacy();
        testUserConfiguration();
        testThreeSectionModel();
        testPresetCatalog();
        testEveryPresetProducesVisibleContent();
        testIndividualComponentKeyLayout();
        testRightPanelGeometry();
        testDefaultBorderConfiguration();
        testIndividualComponentKeycodes();
        testActionRegistry();
    }

    private static void testModeLineSuggestionsAreDisabled() {
        SoulKeysModeLineConfig defaults = SoulKeysModeLineConfig.defaults();
        check(!defaults.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && !defaults.order().contains(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && !defaults.sections().center().contains(
                                SoulKeysModeLine.ComponentId.SUGGESTIONS),
                "the default mode line contains no suggestion component");

        SoulKeysModeLineConfig restored = SoulKeysModeLineConfig.fromSectionStorage(
                "mode,status",
                "prefix,suggestions,search,selection",
                "position,language",
                "mode,status,suggestions,language",
                0);
        check(!restored.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && !restored.order().contains(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && !restored.sections().center().contains(
                                SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && !restored.centerStorage().contains("suggestions")
                        && !restored.visibilityStorage().contains("suggestions"),
                "legacy profiles cannot restore the removed suggestion component");
    }

    private static void testRowGeometry() {
        check(SoulKeysModeLineGeometry.HEIGHT_REFERENCE_ROW_COUNT == 6
                        && SoulKeysModeLineGeometry.sharedRowExtent(300) == 50
                        && SoulKeysModeLineGeometry.sharedRowExtent(301) == 50,
                "five-row Standard and six-row Terminal layouts must share one mode-line height");
        check(SoulKeysModeLineGeometry.sharedRowExtent(0) == 1
                        && SoulKeysModeLineGeometry.sharedRowExtent(-20) == 1,
                "shared mode-line height remains valid for empty or invalid typing budgets");
        check(SoulKeysModeLineGeometry.scaledRowExtent(40, 100) == 40,
                "100 percent mode-line height must preserve one average typing-row extent");
        check(SoulKeysModeLineGeometry.scaledRowExtent(40, 125) == 50
                        && SoulKeysModeLineGeometry.scaledRowExtent(40, 155) == 62
                        && SoulKeysModeLineGeometry.scaledRowExtent(40, 180) == 72,
                "mode-line height scales from the actual average row extent");
        check(SoulKeysModeLineGeometry.scaledRowExtent(40, 20) == 40
                        && SoulKeysModeLineGeometry.scaledRowExtent(40, 250) == 72,
                "mode-line height remains inside the supported 100 to 180 percent range");
        check(SoulKeysModeLineGeometry.scaledRowExtent(0, 100) == 1
                        && SoulKeysModeLineGeometry.contentHeight(20, 24) == 1
                        && SoulKeysModeLineGeometry.contentHeight(20, -5) == 20,
                "mode-line geometry safely handles zero row extents and padding bounds");
        check(SoulKeysModeLineGeometry.topRowTop(8.0f) == 4
                        && SoulKeysModeLineGeometry.topRowTop(0.0f) == 0
                        && SoulKeysModeLineGeometry.topRowTop(7.5f) == 3
                        && SoulKeysModeLineGeometry.topRowTop(-10.0f) == 0,
                "the top mode-line preserves the upstream half-padding inset without negative coordinates");
        check(SoulKeysModeLineGeometry.rescaleRowExtent(50, 125, 155) == 62
                        && SoulKeysModeLineGeometry.rescaleRowExtent(50, 125, 125) == 50
                        && SoulKeysModeLineGeometry.rescaleRowExtent(50, 20, 180) == 90,
                "preset previews rescale the measured row instead of using a hard-coded baseline");
    }

    private static void testTopRowKeyOrder() {
        check(SoulKeysModeLineGeometry.compareKeyPosition(0, 0, 40, 0) < 0,
                "the top mode-line row sorts before the first typing row");
        check(SoulKeysModeLineGeometry.compareKeyPosition(40, 0, 40, 80) < 0,
                "keys within one visual row sort from left to right");
        check(SoulKeysModeLineGeometry.compareKeyPosition(40, 900, 80, 0) < 0,
                "row order takes precedence over horizontal position");
        check(SoulKeysModeLineGeometry.compareKeyPosition(40, 80, 40, 80) == 0,
                "identical visual key positions compare equally");
    }

    private static void testSuggestionSlots() {
        String[] values = {"alpha", "", "gamma"};
        String encoded = SoulKeysModeLineSuggestionSlots.encode(values);
        String[] decoded = SoulKeysModeLineSuggestionSlots.decode(encoded);
        check(decoded.length == 3 && "alpha".equals(decoded[0])
                        && decoded[1].isEmpty() && "gamma".equals(decoded[2]),
                "suggestion slots preserve three positions and empty candidates");
        String[] roles = SoulKeysModeLineSuggestionSlots.compose("history", "primary", "similar");
        check("history".equals(roles[SoulKeysModeLineSuggestionSlots.HISTORY_INDEX])
                        && "primary".equals(roles[SoulKeysModeLineSuggestionSlots.MAIN_INDEX])
                        && "similar".equals(roles[SoulKeysModeLineSuggestionSlots.SIMILAR_INDEX]),
                "history is left, the main prediction is centered, and a similar choice is right");
        check(encoded.chars().filter(value ->
                        value == SoulKeysModeLineSuggestionSlots.SEPARATOR).count() == 2,
                "suggestion encoding always has exactly three slots");
        float panelLeft = 10.0f;
        float panelWidth = 300.0f;
        float panelGap = 4.0f;
        float innerWidth = SoulKeysModeLineSuggestionSlots.slotWidth(panelWidth, panelGap);
        float firstLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, panelGap, 0);
        float secondLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, panelGap, 1);
        float thirdLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, panelGap, 2);
        check(innerWidth > 0.0f && firstLeft == panelLeft
                        && Math.abs((secondLeft - firstLeft) - innerWidth - panelGap) < 0.001f
                        && Math.abs((thirdLeft - secondLeft) - innerWidth - panelGap) < 0.001f
                        && Math.abs(thirdLeft + innerWidth - (panelLeft + panelWidth)) < 0.001f,
                "one full-width suggestion panel contains three equal buttons spanning its entire width");
        check(SoulKeysModeLineSuggestionSlots.hitIndex(
                        firstLeft + innerWidth / 2.0f, panelLeft, panelWidth, panelGap) == 0
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                        secondLeft + innerWidth / 2.0f, panelLeft, panelWidth, panelGap) == 1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                        thirdLeft + innerWidth / 2.0f, panelLeft, panelWidth, panelGap) == 2,
                "each rendered inner button has its own matching touch target");
        check(SoulKeysModeLineSuggestionSlots.hitIndex(12.0f, 10.0f, 100.0f, 4.0f) == 0
                        && SoulKeysModeLineSuggestionSlots.hitIndex(55.0f, 10.0f, 100.0f, 4.0f) == 1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(90.0f, 10.0f, 100.0f, 4.0f) == 2,
                "three equal suggestion buttons map to their exact touch slots");
        check(SoulKeysModeLineSuggestionSlots.hitIndex(42.0f, 10.0f, 100.0f, 4.0f) == -1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(110.0f, 10.0f, 100.0f, 4.0f) == -1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(5.0f, 10.0f, 100.0f, 4.0f) == -1,
                "suggestion gaps and out-of-bounds touches never select a candidate");
        check(SoulKeysModeLineSuggestionSlots.isPopulated(decoded, 0)
                        && !SoulKeysModeLineSuggestionSlots.isPopulated(decoded, 1)
                        && SoulKeysModeLineSuggestionSlots.isPopulated(decoded, 2)
                        && !SoulKeysModeLineSuggestionSlots.isPopulated(decoded, 3),
                "only populated valid suggestion slots can be selected");
        String[] oneVisible = {"", "middle", ""};
        float fixedOneWidth = SoulKeysModeLineSuggestionSlots.slotWidth(
                panelWidth, panelGap, oneVisible);
        float fixedMiddleLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, panelGap, oneVisible, 1);
        check(Math.abs(fixedOneWidth - innerWidth) < 0.001f
                        && Math.abs(fixedMiddleLeft - secondLeft) < 0.001f
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                                fixedMiddleLeft + fixedOneWidth * 0.5f, panelLeft,
                                panelWidth, panelGap, oneVisible) == 1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                                firstLeft + innerWidth * 0.5f, panelLeft,
                                panelWidth, panelGap, oneVisible) == -1
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                                thirdLeft + innerWidth * 0.5f, panelLeft,
                                panelWidth, panelGap, oneVisible) == -1,
                "one populated slot keeps its fixed center position and empty slots stay inactive");
        String[] twoVisible = {"history", "", "similar"};
        float fixedTwoWidth = SoulKeysModeLineSuggestionSlots.slotWidth(
                panelWidth, panelGap, twoVisible);
        float fixedThirdLeft = SoulKeysModeLineSuggestionSlots.slotLeft(
                panelLeft, panelWidth, panelGap, twoVisible, 2);
        check(Math.abs(fixedTwoWidth - innerWidth) < 0.001f
                        && Math.abs(fixedThirdLeft - thirdLeft) < 0.001f
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                                fixedThirdLeft + fixedTwoWidth * 0.5f, panelLeft,
                                panelWidth, panelGap, twoVisible) == 2
                        && SoulKeysModeLineSuggestionSlots.hitIndex(
                                secondLeft + innerWidth * 0.5f, panelLeft,
                                panelWidth, panelGap, twoVisible) == -1,
                "two populated slots retain fixed equal geometry and the empty center stays inactive");
        check(!SoulKeysModeLineSuggestionSlots.hasAny(
                        SoulKeysModeLineSuggestionSlots.encode(new String[] {"", "", ""}))
                        && SoulKeysModeLineSuggestionSlots.hasAny(encoded),
                "separator-only snapshots do not count as visible suggestion content");
        check(SoulKeysModeLineSuggestionSlots.matchesSnapshot(encoded, decoded)
                        && !SoulKeysModeLineSuggestionSlots.matchesSnapshot(
                                encoded, new String[] {"alpha", "beta", "gamma"})
                        && !SoulKeysModeLineSuggestionSlots.matchesSnapshot(
                                encoded, new String[] {"alpha", "", "delta"}),
                "stale displayed candidates are rejected instead of selecting a replacement");

        String[] edgeSlots = {"", "middle", ""};
        String edgeEncoded = SoulKeysModeLineSuggestionSlots.encode(edgeSlots);
        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "STD", "", "", "", edgeEncoded).with(
                        SoulKeysModeLine.ComponentId.SUGGESTIONS, edgeEncoded);
        check(edgeEncoded.equals(display.suggestions)
                        && edgeEncoded.equals(display.componentText(
                                SoulKeysModeLine.ComponentId.SUGGESTIONS))
                        && edgeEncoded.equals(display.withConfiguration(
                                SoulKeysModeLineConfig.defaults()).suggestions),
                "display snapshots preserve leading and trailing empty suggestion slots");
    }

    private static void testSuggestionStripLayout() {
        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.defaults();
        check(config.isVisible(SoulKeysModeLine.ComponentId.POSITION),
                "the default Neovim-style mode-line keeps its cursor column component");
        check(SoulKeysModeLineConfig.CONFIG_VERSION == 6,
                "the column-only cursor-readout migration has a distinct persisted config version");
        check("Col 4".equals(SoulKeysModeLine.formatCursorPosition(
                        "Ln 12 · Col 4", "column-only")),
                "column-only mode-line formatting omits the line number");
        String encoded = SoulKeysModeLineSuggestionSlots.encode(
                new String[] {"alpha", "bravo", "charlie"});
        SoulKeysModeLine.Display words = new SoulKeysModeLine.Display(
                "STD", "", "", "Ln 1 · Col 1", encoded)
                .with(SoulKeysModeLine.ComponentId.LAYOUT, "STD")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .withConfiguration(config);
        String emptyEncoded = SoulKeysModeLineSuggestionSlots.encode(
                new String[] {"", "", ""});
        SoulKeysModeLine.Display noWords = words.with(
                SoulKeysModeLine.ComponentId.SUGGESTIONS, emptyEncoded)
                .withConfiguration(config);
        SoulKeysModeLineLayout.Result noWordLayout = SoulKeysModeLineLayout.arrange(
                noWords, config, 360, 1.0f, 100, 0);
        check(noWordLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS) == null
                        && noWordLayout.centerWidth == 0,
                "separator-only suggestions collapse the entire center panel");
        SoulKeysModeLineLayout.Result wordLayout = SoulKeysModeLineLayout.arrange(
                words, config, 360, 1.0f, 100, 0);
        SoulKeysModeLineLayout.Entry wordButtons =
                wordLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        check(wordButtons != null && wordButtons.width >= 96,
                "the unified three-button suggestion panel retains its minimum touch width");
        check(!config.isVisible(SoulKeysModeLine.ComponentId.LAYOUT)
                        && !config.withVisibility(
                                SoulKeysModeLine.ComponentId.LAYOUT, true).isVisible(
                                        SoulKeysModeLine.ComponentId.LAYOUT),
                "the redundant layout indicator stays hidden, including after legacy customization");
        check(words.withConfiguration(config).component(
                        SoulKeysModeLine.ComponentId.LAYOUT) == null,
                "the statusline never renders a separate keyboard-layout switcher");
        SoulKeysModeLineLayout.Result wideWordLayout = SoulKeysModeLineLayout.arrange(
                words, config, 480, 1.0f, 100, 0);
        SoulKeysModeLineLayout.Entry wideWordButtons =
                wideWordLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        check(wideWordButtons != null && wideWordButtons.width > wordButtons.width,
                "the suggestion panel expands with all available horizontal space on wider keyboards");

        SoulKeysModeLineLayout.Result compactLane = SoulKeysModeLineLayout.arrange(
                words, config, 180, 1.0f, 80, 4);
        SoulKeysModeLineLayout.Entry compactSuggestions =
                compactLane.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        SoulKeysModeLineLayout.Entry compactLanguage =
                compactLane.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(compactSuggestions != null && compactSuggestions.width >= 96
                        && compactLanguage != null && compactLanguage.width >= 44
                        && compactSuggestions.x + compactSuggestions.width + compactLane.gap
                                == compactLanguage.x
                        && compactLanguage.x + compactLanguage.width
                                == compactLane.startX + compactLane.rowWidth,
                "a narrow asymmetric lane preserves a usable Suggestions panel and globe hit target");

        SoulKeysModeLineLayout.Result collapsedLane = SoulKeysModeLineLayout.arrange(
                words, config, 175, 1.0f, 80, 4);
        SoulKeysModeLineLayout.Entry collapsedSuggestions =
                collapsedLane.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        SoulKeysModeLineLayout.Entry collapsedLanguage =
                collapsedLane.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(collapsedSuggestions == null && collapsedLanguage != null
                        && collapsedLanguage.width >= 44,
                "when the narrow center cannot fit, Suggestions collapse while the globe stays tappable");
        int compactPreviousRight = collapsedLane.startX;
        for (SoulKeysModeLineLayout.Entry entry : collapsedLane.entries()) {
            check(entry.width > 0 && entry.x >= compactPreviousRight,
                    "collapsed narrow components retain positive, non-overlapping hit targets");
            compactPreviousRight = entry.x + entry.width + entry.gap;
        }
        check(wordButtons.x == wordLayout.startX + wordLayout.leftWidth + wordLayout.gap
                        && wordButtons.x + wordButtons.width + wordLayout.gap
                                == wordLayout.startX + wordLayout.rowWidth - wordLayout.rightWidth,
                "the single suggestion panel occupies the entire lane between the anchored sides");
        check(wordLayout.centerWidth == wordButtons.width,
                "the center is one Suggestions panel, not three separate mode-line components");
        int suggestionPanelCount = 0;
        for (SoulKeysModeLineLayout.Entry entry : wordLayout.entries()) {
            if (entry.componentId == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
                suggestionPanelCount++;
            }
        }
        check(suggestionPanelCount == 1,
                "the keyboard creates one Suggestions panel containing three inner buttons");
        check(wordButtons.x == wordLayout.startX + wordLayout.leftWidth + wordLayout.gap,
                "the full-width suggestion panel begins after the anchored left group");

        SoulKeysModeLine.Display commands = words
                .with(SoulKeysModeLine.ComponentId.MODE, "R")
                .with(SoulKeysModeLine.ComponentId.STATUS, "C-X")
                .with(SoulKeysModeLine.ComponentId.PREFIX, "C-x");
        SoulKeysModeLineLayout.Result commandLayout = SoulKeysModeLineLayout.arrange(
                commands, config, 480, 1.0f, 100, 0);
        SoulKeysModeLineLayout.Entry commandButtons =
                commandLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        check(commandButtons != null && commandButtons.width >= 96
                        && commandLayout.find(SoulKeysModeLine.ComponentId.PREFIX) == null,
                "pending command hints occupy the single full-width Suggestions panel");

        SoulKeysModeLineLayout.Result denseCommandLayout = SoulKeysModeLineLayout.arrange(
                commands, config, 360, 1.0f, 100, 4);
        SoulKeysModeLineLayout.Entry denseButtons =
                denseCommandLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        check(denseButtons != null && denseButtons.width >= 96,
                "suggestion buttons keep priority over optional center labels in dense layouts");
        check(denseCommandLayout.leftWidth <= 126
                        && denseCommandLayout.rightWidth <= 116,
                "left and right controls keep compact natural widths instead of stretching");
        SoulKeysModeLineLayout.Entry densePrefix =
                denseCommandLayout.find(SoulKeysModeLine.ComponentId.PREFIX);
        SoulKeysModeLineLayout.Entry denseLanguage =
                denseCommandLayout.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(densePrefix == null && denseLanguage != null,
                "a populated Suggestions panel replaces separate center labels");
        check(denseCommandLayout.centerWidth == denseCommandLayout.rowWidth
                        - denseCommandLayout.leftWidth - denseCommandLayout.rightWidth
                        - 2 * denseCommandLayout.gap,
                "the Suggestions-containing center region fills every pixel between fixed side regions");
        check(denseButtons.x == denseCommandLayout.startX
                        + denseCommandLayout.leftWidth + denseCommandLayout.gap,
                "the suggestion panel starts immediately after the anchored left region");
        SoulKeysModeLineLayout.Result wideCommandLayout = SoulKeysModeLineLayout.arrange(
                commands, config, 640, 1.0f, 100, 4);
        SoulKeysModeLineLayout.Entry wideButtons =
                wideCommandLayout.find(SoulKeysModeLine.ComponentId.SUGGESTIONS);
        check(wideButtons != null && wideButtons.width > denseButtons.width,
                "the three-button suggestion strip grows with the available center lane");
        SoulKeysModeLineLayout.Entry wideLanguage =
                wideCommandLayout.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(wideLanguage != null
                        && wideLanguage.x + wideLanguage.width == wideCommandLayout.rowWidth,
                "the language control remains anchored to the right edge as the center grows");
    }

    private static void testProfileMigration() {
        SoulKeysModeLinePresets.Preset neovim =
                SoulKeysModeLinePresets.find("neovim");
        check(neovim != null && neovim.width == 100 && neovim.height == 24
                        && neovim.gap == 0 && neovim.radius == 0
                        && neovim.opacity == 100 && "theme".equals(neovim.palette)
                        && "square".equals(neovim.shape)
                        && "mono".equals(neovim.typeface)
                        && "line".equals(neovim.surface)
                        && "none".equals(neovim.animation),
                "Neovim preset exposes canonical defaults for profile capture and restore");

        SoulKeysModeLineProfileMigration.Result customized =
                SoulKeysModeLineProfileMigration.migrate(
                        "mode,status", true, "column-only", true, "code-globe", 4, 6);
        check(customized.visible.contains("position")
                        && "column-only".equals(customized.rightPositionFormat)
                        && "code-globe".equals(customized.rightLanguageStyle)
                        && customized.sectionVersion == 6,
                "legacy profile migration preserves explicit cursor and language choices");

        SoulKeysModeLineProfileMigration.Result defaults =
                SoulKeysModeLineProfileMigration.migrate(
                        "mode,status", false, null, false, null, 4, 6);
        check(defaults.visible.contains("position")
                        && "column-only".equals(defaults.rightPositionFormat)
                        && "globe-code".equals(defaults.rightLanguageStyle)
                        && defaults.sectionVersion == 6,
                "legacy profile migration fills missing 0.8.9 mode-line defaults");

        SoulKeysModeLineProfileMigration.Result current =
                SoulKeysModeLineProfileMigration.migrate(
                        "mode,status", true, "short", true, "globe", 5, 6);
        check("mode,status".equals(current.visible)
                        && "short".equals(current.rightPositionFormat)
                        && "globe".equals(current.rightLanguageStyle)
                        && current.sectionVersion == 6,
                "current profile schema does not rewrite saved user options");

        SoulKeysModeLineProfileMigration.Result versionFive = 
                SoulKeysModeLineProfileMigration.migrate(
                        "mode,status", true, "short", true, "globe", 5, 6);
        check("mode,status".equals(versionFive.visible)
                        && "short".equals(versionFive.rightPositionFormat)
                        && "globe".equals(versionFive.rightLanguageStyle),
                "version-five profiles preserve an intentionally hidden Position component");
    }

    private static void testSuggestionPresses() {
        SoulKeysModeLineSuggestionPresses presses =
                new SoulKeysModeLineSuggestionPresses();
        check(presses.update(1, 0) == 1,
                "a pointer press highlights the left history slot");
        check(presses.update(2, 2) == 5,
                "a second pointer can press the right slot without clearing the first");
        check(presses.update(3, 0) == 5,
                "two pointers can share the same pressed slot");
        check(presses.update(1, -1) == 5,
                "releasing one pointer preserves slots still held by other pointers");
        check(presses.update(3, -1) == 4,
                "the left slot clears only after its final pointer releases");
        check(presses.update(2, 1) == 2,
                "a pointer moving between slots updates the pressed mask");
        check(presses.update(2, 1) == 2,
                "duplicate pointer-position updates do not change the pressed mask");
        check(presses.update(2, -1) == 0,
                "releasing the final pointer clears the pressed mask");
        check(presses.update(4, 9) == 0 && presses.update(4, -1) == 0,
                "invalid logical slots never enter pressed state");
        presses.update(5, 1);
        check(presses.clear() == 0 && presses.update(5, -1) == 0,
                "input-session cleanup releases every tracked pointer");

        SoulKeysModeLine.Display pressSnapshot = SoulKeysModeLine.describe(
                "readline", false, false, "", false, false, "",
                false, false, false);
        SoulKeysModeLine.Display refreshedSnapshot = pressSnapshot.with(
                SoulKeysModeLine.ComponentId.STATUS, "UPDATED");
        check(presses.update(6, 1, pressSnapshot) == 2
                        && presses.update(6, -1, null) == 0
                        && presses.update(6, 2, refreshedSnapshot) == 4
                        && presses.slotForPointer(6) == 2
                        && presses.displayForPointer(6) == pressSnapshot,
                "a pointer retains its original display snapshot while sliding across slots");
        check(presses.release(6) == 0 && presses.displayForPointer(6) == null,
                "the original suggestion snapshot is cleared after its key action completes");

        check(presses.update(7, -1, pressSnapshot) == 0
                        && presses.update(7, 0, refreshedSnapshot) == 1
                        && presses.displayForPointer(7) == pressSnapshot,
                "a press that starts in an empty suggestion slot cannot adopt later candidates");
        presses.release(7);
    }

    private static void testSuggestionHistory() {
        SoulKeysModeLineSuggestionHistory history = new SoulKeysModeLineSuggestionHistory();
        check(history.size() == 0 && history.match("he").isEmpty(),
                "history starts empty and has no prefix match");
        history.remember("hello");
        history.remember("second");
        history.remember("help");
        check("help".equals(history.match("he")),
                "the left slot chooses the newest word matching the typed prefix");
        check("hello".equals(history.match("HELL")),
                "history prefix matching is case-insensitive");
        check("second".equals(history.match("se")),
                "a different prefix selects its matching historical word");
        check(history.match("hello").isEmpty(),
                "an exact historical word is not offered as an autocomplete completion");
        check("hello".equals(history.match("he", "help")),
                "history skips a match already shown by the dictionary");
        check(history.match("").isEmpty() && history.match(null).isEmpty(),
                "empty prefixes never expose unrelated history");
        history.remember("HELLO");
        check("HELLO".equals(history.match("he")) && history.size() == 3,
                "remembering an existing word refreshes it to most-recent position");
        history.remember(" ");
        check(history.size() == 3, "empty values are not added to history");
        history.clear();
        check(history.size() == 0 && history.match("he").isEmpty(),
                "history is cleared when the editor input session ends");
    }

    private static void testSuggestionContext() {
        String words = " \\t.,;:!?";
        String sentences = ".!?";
        check("hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                        "hello ", words, sentences)),
                "next-word context reads the final completed word after a single word");
        check("world".equals(SoulKeysModeLineSuggestionContext.previousWord(
                        "hello world ", words, sentences)),
                "next-word context reads the immediate previous word, not the older word");
        check("world".equals(SoulKeysModeLineSuggestionContext.previousWord(
                        "hello. world ", words, sentences)),
                "next-word context works after the first word of a new sentence");
        check("hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                        "hello, ", words, sentences))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello. ", words, sentences))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello! ", words, sentences))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello?! ", words, sentences)),
                "previous-word extraction retains completed words before sentence punctuation");
        check(SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                        "hello. ", sentences)
                        && SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello.\"", sentences)
                        && SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello! ", sentences)
                        && SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "!? ", sentences)
                        && !SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello, ", sentences)
                        && !SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello ", sentences),
                "sentence boundaries include closing marks but exclude commas and ordinary spaces");
        check(SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                        "hello. ", sentences)
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello. ", words, sentences)),
                "sentence-ending contexts are rejected without corrupting previous-word extraction");
        check(SoulKeysModeLineSuggestionContext.previousWord(
                        "!? ", words, sentences).isEmpty()
                        && SoulKeysModeLineSuggestionContext.previousWord(
                                " \\t ", words, sentences).isEmpty()
                        && SoulKeysModeLineSuggestionContext.previousWord(
                                "", words, sentences).isEmpty(),
                "punctuation-only and whitespace-only contexts stay suppressed");
        StringBuilder clipped = new StringBuilder();
        for (int i = 0; i < SoulKeysModeLineSuggestionContext.MAX_CONTEXT_CHARACTERS; i++) {
            clipped.append('x');
        }
        check(SoulKeysModeLineSuggestionContext.previousWord(
                        clipped.toString(), words, sentences).isEmpty(),
                "a word clipped by the lookback window is not used as a prediction seed");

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
        }
        check(">_".equals(display.componentText(SoulKeysModeLine.ComponentId.BRAND))
                        && "⌘".equals(display.componentText(SoulKeysModeLine.ComponentId.MODE))
                        && display.componentText(SoulKeysModeLine.ComponentId.STATUS).isEmpty()
                        && "Ln 4 · Col 12".equals(
                                display.componentText(SoulKeysModeLine.ComponentId.POSITION)),
                "renderer-facing component values reflect the active editor snapshot");
        check("language".equals(SoulKeysModeLine.ComponentId.LANGUAGE.key),
                "the fixed language control has a stable component identity");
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
        check(defaults.order().size() == 12
                        && defaults.order().get(11) == SoulKeysModeLine.ComponentId.LANGUAGE
                        && defaults.order().get(5) == SoulKeysModeLine.ComponentId.CUSTOM
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.STATUS)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.POSITION)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.ENGINE)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.LAYOUT)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.DETAIL)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.SELECTION)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.SEARCH)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.PREFIX)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.MODIFIERS)
                        && defaults.isVisible(SoulKeysModeLine.ComponentId.LANGUAGE)
                        && !defaults.isVisible(SoulKeysModeLine.ComponentId.CUSTOM),
                "Neovim default stays minimal while temporary context appears only when populated");

        SoulKeysModeLineConfig reordered = defaults
                .move(SoulKeysModeLine.ComponentId.MODE, 1);
        check(reordered.sections().left().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && reordered.sections().left().get(1) == SoulKeysModeLine.ComponentId.MODE
                        && reordered.sections().right().get(
                                reordered.sections().right().size() - 1)
                                == SoulKeysModeLine.ComponentId.LANGUAGE,
                "component ordering changes only within its section and keeps the globe pinned");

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
                        && configured.alignment == 2
                        && configured.components().get(0).id
                                == SoulKeysModeLine.ComponentId.STATUS,
                "display snapshot applies order, visibility and density");

        SoulKeysModeLineConfig restored = SoulKeysModeLineConfig.fromStorage(
                "status,mode,status,invalid", "mode,language", 99);
        check(restored.order().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && restored.order().get(1) == SoulKeysModeLine.ComponentId.MODE
                        && restored.order().get(11) == SoulKeysModeLine.ComponentId.LANGUAGE
                        && restored.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && !restored.isVisible(SoulKeysModeLine.ComponentId.BRAND)
                        && restored.density() == 2,
                "stored config removes duplicates, ignores unknown IDs and clamps density");


        SoulKeysModeLineConfig rightAligned = defaults.withAlignment(
                SoulKeysModeLineConfig.ALIGN_RIGHT);
        check(rightAligned.alignment() == SoulKeysModeLineConfig.ALIGN_RIGHT
                        && defaults.alignment() == SoulKeysModeLineConfig.DEFAULT_ALIGNMENT,
                "center-region alignment is independently configurable without mutating the default snapshot");
        SoulKeysModeLineConfig rightAlignedAfterSectionEdit = rightAligned.withSections(
                rightAligned.sections().move(SoulKeysModeLine.ComponentId.PREFIX, 1));
        check(rightAlignedAfterSectionEdit.alignment() == SoulKeysModeLineConfig.ALIGN_RIGHT,
                "moving or reordering a component must not silently reset center alignment");
        SoulKeysModeLineConfig alignedStorage = SoulKeysModeLineConfig.fromSectionStorage(
                defaults.leftStorage(), defaults.centerStorage(), defaults.rightStorage(),
                defaults.visibilityStorage(), defaults.density(),
                SoulKeysModeLineConfig.ALIGN_RIGHT);
        check(alignedStorage.alignment() == SoulKeysModeLineConfig.ALIGN_RIGHT,
                "section-based preferences preserve the selected center alignment");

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
        check("language".equals(hidden.visibilityStorage()),
                "the globe remains enabled while every optional component is hidden");
    }

    private static void testThreeSectionModel() {
        SoulKeysModeLineSections defaults = SoulKeysModeLineSections.defaults();
        check(defaults.left().get(0) == SoulKeysModeLine.ComponentId.MODE
                        && defaults.left().get(1) == SoulKeysModeLine.ComponentId.STATUS
                        && defaults.regionOf(SoulKeysModeLine.ComponentId.LAYOUT) == null
                        && defaults.center().get(0) == SoulKeysModeLine.ComponentId.PREFIX
                        && defaults.center().get(1) == SoulKeysModeLine.ComponentId.SEARCH
                        && defaults.center().get(2) == SoulKeysModeLine.ComponentId.SELECTION
                        && defaults.center().size() == 3
                        && defaults.right().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && defaults.right().get(defaults.right().size() - 1)
                                == SoulKeysModeLine.ComponentId.LANGUAGE,
                "the section model defines stable semantic Left, Center and Right defaults");

        SoulKeysModeLineSections migrated =
                SoulKeysModeLineSections.migrateLegacyOrder(
                        "brand,search,status,prefix,position,mode,suggestions,language,status,unknown");
        check(migrated.left().get(0) == SoulKeysModeLine.ComponentId.BRAND
                        && migrated.left().get(1) == SoulKeysModeLine.ComponentId.STATUS
                        && migrated.left().get(2) == SoulKeysModeLine.ComponentId.MODE
                        && migrated.center().get(0) == SoulKeysModeLine.ComponentId.SEARCH
                        && migrated.center().get(1) == SoulKeysModeLine.ComponentId.PREFIX
                        && migrated.center().get(2) == SoulKeysModeLine.ComponentId.SELECTION
                        && migrated.center().size() == 3
                        && !migrated.center().contains(
                                SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && migrated.right().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && migrated.right().get(migrated.right().size() - 1)
                                == SoulKeysModeLine.ComponentId.LANGUAGE,
                "legacy flat order migrates by semantic region while preserving in-region order");

        SoulKeysModeLineSections restored = SoulKeysModeLineSections.fromStorage(
                "status,mode,status,invalid", "search,prefix", "language,position,language");
        check(restored.left().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && restored.left().get(1) == SoulKeysModeLine.ComponentId.MODE
                        && restored.center().get(0) == SoulKeysModeLine.ComponentId.SEARCH
                        && restored.center().get(1) == SoulKeysModeLine.ComponentId.PREFIX
                        && restored.right().get(0) == SoulKeysModeLine.ComponentId.POSITION
                        && restored.right().get(restored.right().size() - 1)
                                == SoulKeysModeLine.ComponentId.LANGUAGE,
                "section storage removes duplicate and unknown IDs and keeps Language pinned right");

        SoulKeysModeLineSections moved = defaults
                .move(SoulKeysModeLine.ComponentId.PREFIX, 1)
                .moveTo(SoulKeysModeLine.ComponentId.MODE,
                        SoulKeysModeLineSections.Region.CENTER);
        check(moved.regionOf(SoulKeysModeLine.ComponentId.MODE)
                        == SoulKeysModeLineSections.Region.CENTER
                        && moved.center().get(moved.center().size() - 1)
                                == SoulKeysModeLine.ComponentId.MODE
                        && moved.regionOf(SoulKeysModeLine.ComponentId.LANGUAGE)
                                == SoulKeysModeLineSections.Region.RIGHT
                        && moved.moveTo(SoulKeysModeLine.ComponentId.LANGUAGE,
                                SoulKeysModeLineSections.Region.LEFT) == moved,
                "components move explicitly between sections and reorder only within their section");

        check(defaults.leftStorage().contains("mode")
                        && defaults.centerStorage().startsWith("prefix,")
                        && defaults.rightStorage().endsWith("language"),
                "each section has an independent stable storage representation");

        SoulKeysModeLineConfig legacyConfig = SoulKeysModeLineConfig.fromStorage(
                "brand,search,status,prefix,position,mode,suggestions,language",
                "brand,mode,status,position", 0);
        check(legacyConfig.sections().left().get(0) == SoulKeysModeLine.ComponentId.BRAND
                        && legacyConfig.sections().left().get(1) == SoulKeysModeLine.ComponentId.STATUS
                        && legacyConfig.sections().left().get(2) == SoulKeysModeLine.ComponentId.MODE
                        && legacyConfig.sections().center().get(0)
                                == SoulKeysModeLine.ComponentId.SEARCH
                        && legacyConfig.sections().center().get(1)
                                == SoulKeysModeLine.ComponentId.PREFIX
                        && legacyConfig.sections().right().get(0)
                                == SoulKeysModeLine.ComponentId.POSITION,
                "legacy flat configuration is adapted into semantic sections without losing order");

        SoulKeysModeLineConfig sectionConfig =
                SoulKeysModeLineConfig.fromSectionStorage(
                        "status,mode", "search,prefix", "language,position",
                        "mode,status,position", 1);
        check(sectionConfig.sections().left().get(0) == SoulKeysModeLine.ComponentId.STATUS
                        && sectionConfig.sections().center().get(0)
                                == SoulKeysModeLine.ComponentId.SEARCH
                        && sectionConfig.sections().right().get(0)
                                == SoulKeysModeLine.ComponentId.POSITION
                        && sectionConfig.rightStorage().endsWith("language"),
                "the primary configuration loads and exposes the three independent sections");
        SoulKeysModeLineConfig sectionChanged =
                sectionConfig.withSections(sectionConfig.sections().moveTo(
                        SoulKeysModeLine.ComponentId.MODE,
                        SoulKeysModeLineSections.Region.CENTER));
        check(sectionChanged.sections().regionOf(SoulKeysModeLine.ComponentId.MODE)
                        == SoulKeysModeLineSections.Region.CENTER
                        && sectionChanged.isVisible(SoulKeysModeLine.ComponentId.MODE)
                        && sectionChanged.density() == 1,
                "section changes preserve component visibility and independent density");
    }

    private static void testPresetCatalog() {
        SoulKeysModeLinePresets.Preset[] presets = SoulKeysModeLinePresets.all();
        check(presets.length == 30, "mode line exposes all 30 minimal and advanced presets");
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        java.util.HashSet<String> layouts = new java.util.HashSet<String>();
        java.util.HashSet<String> palettes = new java.util.HashSet<String>();
        java.util.HashSet<String> shapes = new java.util.HashSet<String>();
        java.util.HashSet<String> typefaces = new java.util.HashSet<String>();
        java.util.HashSet<String> surfaces = new java.util.HashSet<String>();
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
            palettes.add(preset.palette);
            shapes.add(preset.shape);
            typefaces.add(preset.typeface);
            surfaces.add(preset.surface);
            check(preset.rowHeightScale >= 100 && preset.rowHeightScale <= 180
                            && preset.description != null && !preset.description.isEmpty(),
                    "preset " + preset.id + " defines a supported real row height and design description");
        }
        check(layouts.size() >= 20, "presets contain distinct layouts and geometry");
        check(palettes.size() >= 10 && shapes.size() >= 8
                        && typefaces.size() >= 3 && surfaces.size() >= 5,
                "preset gallery uses genuinely different palettes, key shapes, typefaces and surfaces");
        SoulKeysModeLinePresets.Preset neovim = SoulKeysModeLinePresets.find("neovim");
        check(neovim != null && neovim.minimal
                        && "mode,status,prefix,search,selection,position,language"
                                .equals(neovim.visible)
                        && "theme".equals(neovim.palette)
                        && "square".equals(neovim.shape)
                        && "mono".equals(neovim.typeface)
                        && "line".equals(neovim.surface)
                        && "none".equals(neovim.animation)
                        && neovim.gap == 0 && neovim.radius == 0
                        && neovim.opacity == 100,
                "Neovim preset is a minimal theme-matched line with mode, context and language only");
        SoulKeysModeLinePresets.Preset lualine = SoulKeysModeLinePresets.find("lualine");
        SoulKeysModeLinePresets.Preset cursorline = SoulKeysModeLinePresets.find("cursorline");
        check(lualine != null && lualine.minimal
                        && "mode,status,engine,layout,position".equals(lualine.visible)
                        && cursorline != null && cursorline.minimal
                        && "engine,position".equals(cursorline.visible),
                "Lualine and Cursorline offer distinct minimal statusline layouts");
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
                check(component.id == SoulKeysModeLine.ComponentId.LANGUAGE
                                || config.isVisible(component.id),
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

    private static void testIndividualComponentKeyLayout() {
        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.defaults();
        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "⌘", "ACTIVE", "TEXT", "Ln 12 · Col 4", "C-x f  ·  C-x u")
                .with(SoulKeysModeLine.ComponentId.ENGINE, "READLINE")
                .with(SoulKeysModeLine.ComponentId.LAYOUT, "TERMINAL")
                .with(SoulKeysModeLine.ComponentId.SELECTION, "MARK")
                .with(SoulKeysModeLine.ComponentId.SEARCH, "SEARCH")
                .with(SoulKeysModeLine.ComponentId.PREFIX, "C-x")
                .with(SoulKeysModeLine.ComponentId.MODIFIERS, "CTRL")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .withConfiguration(config);
        SoulKeysModeLine.Display idleDisplay = display
                .with(SoulKeysModeLine.ComponentId.PREFIX, "")
                .with(SoulKeysModeLine.ComponentId.SEARCH, "")
                .with(SoulKeysModeLine.ComponentId.SELECTION, "")
                .with(SoulKeysModeLine.ComponentId.SUGGESTIONS, "")
                .withConfiguration(config);
        SoulKeysModeLineLayout.Result layout = SoulKeysModeLineLayout.arrange(
                idleDisplay, config, 420, 1.0f, 100, 4);
        check(layout.entries().size() > 1
                        && layout.find(SoulKeysModeLine.ComponentId.LANGUAGE) != null,
                "the mode line is built from multiple component keys and pins the globe key");
        int previousRight = -1;
        for (SoulKeysModeLineLayout.Entry entry : layout.entries()) {
            check(entry.width > 0 && entry.x >= 0
                            && entry.x + entry.width <= layout.startX + layout.rowWidth,
                    "component key bounds fit inside the mode-line row");
            check(entry.x >= previousRight,
                    "independent component key hit regions never overlap");
            previousRight = entry.x + entry.width + entry.gap;
        }
        check(layout.entries().get(layout.entries().size() - 1).componentId
                        == SoulKeysModeLine.ComponentId.LANGUAGE,
                "the globe remains the final pinned component key");

        SoulKeysModeLineConfig narrowConfig = config.withVisibility(
                SoulKeysModeLine.ComponentId.DETAIL, false);
        SoulKeysModeLineLayout.Result narrow = SoulKeysModeLineLayout.arrange(
                display, narrowConfig, 280, 1.0f, 82, 3);
        check(narrow.find(SoulKeysModeLine.ComponentId.LANGUAGE) != null
                        && narrow.find(SoulKeysModeLine.ComponentId.DETAIL) == null,
                "hidden components are removed while the fixed globe remains present");
        int narrowEnd = 0;
        for (SoulKeysModeLineLayout.Entry entry : narrow.entries()) {
            check(entry.x >= narrowEnd, "narrow component touch regions remain disjoint");
            narrowEnd = entry.x + entry.width + entry.gap;
        }
        check(narrowEnd <= narrow.startX + narrow.rowWidth + narrow.gap,
                "narrow layout never extends beyond the configured row width");

        SoulKeysModeLineConfig centeredConfig = config
                .withVisibility(SoulKeysModeLine.ComponentId.PREFIX, true)
                .withVisibility(SoulKeysModeLine.ComponentId.STATUS, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SEARCH, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SELECTION, false)
                .withVisibility(SoulKeysModeLine.ComponentId.SUGGESTIONS, false);
        SoulKeysModeLine.Display centeredDisplay = display.with(
                SoulKeysModeLine.ComponentId.PREFIX, "C-x")
                .withConfiguration(centeredConfig);
        SoulKeysModeLineLayout.Result anchored = SoulKeysModeLineLayout.arrange(
                centeredDisplay, centeredConfig, 420, 1.0f, 80, 0);
        SoulKeysModeLineLayout.Entry leftMode =
                anchored.find(SoulKeysModeLine.ComponentId.MODE);
        SoulKeysModeLineLayout.Entry centerPrefix =
                anchored.find(SoulKeysModeLine.ComponentId.PREFIX);
        SoulKeysModeLineLayout.Entry rightPosition =
                anchored.find(SoulKeysModeLine.ComponentId.POSITION);
        SoulKeysModeLineLayout.Entry globe =
                anchored.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(leftMode != null && leftMode.x == anchored.startX
                        && centerPrefix != null
                        && centerPrefix.region == SoulKeysModeLineSections.Region.CENTER
                        && centerPrefix.x + anchored.centerWidth / 2
                                == anchored.startX + anchored.rowWidth / 2
                        && rightPosition != null && globe != null
                        && rightPosition.x + rightPosition.width <= globe.x
                        && globe.x + globe.width == anchored.startX + anchored.rowWidth,
                "Left and Right stay edge-anchored while Center remains geometrically centered");
        check(anchored.leftWidth + anchored.rightWidth <= anchored.rowWidth
                        && anchored.centerWidth <= anchored.rowWidth,
                "three section widths fit without overlap");

        SoulKeysModeLineConfig centerLeftConfig = centeredConfig.withAlignment(
                SoulKeysModeLineConfig.ALIGN_LEFT);
        SoulKeysModeLineLayout.Result centerLeft = SoulKeysModeLineLayout.arrange(
                centeredDisplay, centerLeftConfig, 420, 1.0f, 80, 0);
        int leftLaneEdge = centerLeft.startX
                + Math.max(centerLeft.leftWidth, centerLeft.rightWidth);
        check(centerLeft.find(SoulKeysModeLine.ComponentId.PREFIX) != null
                        && centerLeft.find(SoulKeysModeLine.ComponentId.PREFIX).x == leftLaneEdge,
                "Center can align to the left edge of its symmetric safe lane");

        SoulKeysModeLineConfig centerRightConfig = centeredConfig.withAlignment(
                SoulKeysModeLineConfig.ALIGN_RIGHT);
        SoulKeysModeLineLayout.Result centerRight = SoulKeysModeLineLayout.arrange(
                centeredDisplay, centerRightConfig, 420, 1.0f, 80, 0);
        SoulKeysModeLineLayout.Entry centerRightLast =
                centerRight.find(SoulKeysModeLine.ComponentId.PREFIX);
        int rightLaneEdge = centerRight.startX + centerRight.rowWidth
                - Math.max(centerRight.leftWidth, centerRight.rightWidth);
        check(centerRightLast != null
                        && centerRightLast.x + centerRightLast.width == rightLaneEdge,
                "Center can align to the right edge of its symmetric safe lane");
        check(layout.find(SoulKeysModeLine.ComponentId.PREFIX) == null
                        && layout.centerWidth == 0,
                "an empty Center section collapses without reserving space");
    }

    private static void testRightPanelGeometry() {
        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.defaults()
                .withVisibility(SoulKeysModeLine.ComponentId.POSITION, true);
        SoulKeysModeLine.Display display = new SoulKeysModeLine.Display(
                "⌘", "ACTIVE", "TEXT", "Ln 12 · Col 4", "")
                .with(SoulKeysModeLine.ComponentId.PREFIX, "C-x")
                .with(SoulKeysModeLine.ComponentId.LANGUAGE, "EN")
                .withConfiguration(config);
        SoulKeysModeLineLayout.Result layout = SoulKeysModeLineLayout.arrange(
                display, config, 420, 1.0f, 100, 4, 8, 12);
        SoulKeysModeLineLayout.Entry left =
                layout.find(SoulKeysModeLine.ComponentId.MODE);
        SoulKeysModeLineLayout.Entry prefix =
                layout.find(SoulKeysModeLine.ComponentId.PREFIX);
        SoulKeysModeLineLayout.Entry position =
                layout.find(SoulKeysModeLine.ComponentId.POSITION);
        SoulKeysModeLineLayout.Entry language =
                layout.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(left != null && left.x == layout.startX
                        && prefix != null && position != null && language != null,
                "right-panel customization must retain all three semantic regions");
        check(position.gap == 8 && position.x + position.width + 8 == language.x,
                "right-panel component spacing is independent from the global component gap");
        check(language.x + language.width == layout.startX + layout.rowWidth - 12,
                "the pinned language control respects the independent right edge inset");
        check(left.x + left.width <= prefix.x
                        && prefix.x + prefix.width <= position.x,
                "right-panel spacing and inset must not overlap the anchored center lane");
        check(layout.leftWidth == 106 && layout.rightWidth == 104,
                "left and right panels keep their compact natural widths without stretching");
        check(prefix.x + prefix.width / 2
                        == layout.startX + (layout.rowWidth - 12) / 2,
                "the Center region stays centered between the anchored side panels");

        SoulKeysModeLineLayout.Result narrow = SoulKeysModeLineLayout.arrange(
                display, config, 220, 1.0f, 100, 3, 12, 18);
        int previousRight = 0;
        for (SoulKeysModeLineLayout.Entry entry : narrow.entries()) {
            check(entry.x >= previousRight,
                    "narrow right-panel layout keeps component hit regions disjoint");
            previousRight = entry.x + entry.width + entry.gap;
        }
        SoulKeysModeLineLayout.Entry narrowLanguage =
                narrow.find(SoulKeysModeLine.ComponentId.LANGUAGE);
        check(narrowLanguage != null
                        && narrowLanguage.x + narrowLanguage.width
                                == narrow.startX + narrow.rowWidth - 18,
                "the language control remains pinned with a right inset under width pressure");
    }

    private static void testDefaultBorderConfiguration() {
        check(SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH == 1
                        && "row".equals(SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE)
                        && SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY == 65
                        && SoulKeysModeLinePresets.DEFAULT_BORDER_INSET == 0
                        && "muted".equals(SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR)
                        && SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS == 6,
                "the default mode-line uses a subtle muted whole-row border with rounded corners");
    }

    private static void testIndividualComponentKeycodes() {
        SoulKeysModeLine.ComponentId[] components =
                SoulKeysModeLine.ComponentId.values();
        check(components.length == 14,
                "the XML and Java keycode contract has fourteen stable components");
        for (int i = 0; i < components.length; i++) {
            SoulKeysModeLine.ComponentId component = components[i];
            int keyCode = SoulKeysModes.keyCodeForModeLineComponent(component);
            check(keyCode == -29100 - i
                            && SoulKeysModes.isModeLineComponentKeyCode(keyCode)
                            && SoulKeysModes.modeLineComponentForKeyCode(keyCode) == component,
                    "component keycode round-trips for " + component.key);
        }
        check(!SoulKeysModes.isModeLineComponentKeyCode(-29001)
                        && !SoulKeysModes.isModeLineComponentKeyCode(-29114)
                        && SoulKeysModes.modeLineComponentForKeyCode(-29001) == null
                        && SoulKeysModes.keyCodeForModeLineComponent(null) == 0,
                "unrelated and out-of-range keycodes never become component actions");
    }

    private static void testActionRegistry() {
        SoulKeysModeLine.ComponentId brand = SoulKeysModeLine.ComponentId.BRAND;
        SoulKeysModeLine.ComponentId engine = SoulKeysModeLine.ComponentId.ENGINE;
        SoulKeysModeLine.ComponentId layout = SoulKeysModeLine.ComponentId.LAYOUT;
        SoulKeysModeLine.ComponentId status = SoulKeysModeLine.ComponentId.STATUS;
        check(SoulKeysModeLineActions.supportsTapAction(brand)
                        && !SoulKeysModeLineActions.supportsTapAction(
                                SoulKeysModeLine.ComponentId.MODE)
                        && !SoulKeysModeLineActions.supportsTapAction(engine)
                        && !SoulKeysModeLineActions.supportsTapAction(layout)
                        && !SoulKeysModeLineActions.supportsTapAction(
                                SoulKeysModeLine.ComponentId.LANGUAGE)
                        && !SoulKeysModeLineActions.supportsTapAction(
                                SoulKeysModeLine.ComponentId.SUGGESTIONS)
                        && SoulKeysModeLineActions.usesLayoutGesture(
                                SoulKeysModeLine.ComponentId.MODE)
                        && !SoulKeysModeLineActions.usesLayoutGesture(engine)
                        && !SoulKeysModeLineActions.usesLayoutGesture(layout),
                "Only the far-left Mode glyph owns fixed layout gestures; other components do not duplicate them");
        check(SoulKeysModeLineActions.defaultFor(brand)
                        == SoulKeysModeLineActions.Action.OPEN_HOME
                        && SoulKeysModeLineActions.defaultFor(engine)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.defaultFor(layout)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.defaultFor(status)
                                == SoulKeysModeLineActions.Action.OPEN_ENGINE_SETTINGS
                        && SoulKeysModeLineActions.defaultFor(SoulKeysModeLine.ComponentId.MODE)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.defaultFor(SoulKeysModeLine.ComponentId.PREFIX)
                                == SoulKeysModeLineActions.Action.OPEN_ENGINE_SETTINGS
                        && SoulKeysModeLineActions.defaultFor(SoulKeysModeLine.ComponentId.SEARCH)
                                == SoulKeysModeLineActions.Action.OPEN_ENGINE_SETTINGS
                        && SoulKeysModeLineActions.defaultFor(SoulKeysModeLine.ComponentId.SELECTION)
                                == SoulKeysModeLineActions.Action.OPEN_ENGINE_SETTINGS
                        && SoulKeysModeLineActions.defaultFor(SoulKeysModeLine.ComponentId.POSITION)
                                == SoulKeysModeLineActions.Action.OPEN_KEYBOARD_SETTINGS
                        && SoulKeysModeLineActions.defaultFor(
                                SoulKeysModeLine.ComponentId.CUSTOM)
                                == SoulKeysModeLineActions.Action.OPEN_MODE_LINE_SETTINGS,
                "customizable components have valid generic actions while layout controls use fixed gestures");
        check(SoulKeysModeLineActions.actionFor("", engine)
                        == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor("", layout)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor("mode=switch_engine",
                                SoulKeysModeLine.ComponentId.MODE)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor("", status)
                                == SoulKeysModeLineActions.Action.OPEN_ENGINE_SETTINGS,
                "fixed gesture components bypass the generic tap-action registry");

        String configured = SoulKeysModeLineActions.withAction("",
                status, SoulKeysModeLineActions.Action.OPEN_APPEARANCE_SETTINGS);
        SoulKeysModeLineActions.Action[] resolvedActions =
                SoulKeysModeLineActions.resolve(configured);
        check(SoulKeysModeLineActions.actionFor(configured, status)
                        == SoulKeysModeLineActions.Action.OPEN_APPEARANCE_SETTINGS
                        && SoulKeysModeLineActions.actionFor(resolvedActions, status)
                                == SoulKeysModeLineActions.Action.OPEN_APPEARANCE_SETTINGS
                        && SoulKeysModeLineActions.actionFor(resolvedActions, engine)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor(resolvedActions, layout)
                                == SoulKeysModeLineActions.Action.NONE,
                "component actions resolve custom overrides and defaults into a reusable table");
        String disabled = SoulKeysModeLineActions.withAction("",
                brand, SoulKeysModeLineActions.Action.NONE);
        check("brand=none".equals(disabled)
                        && SoulKeysModeLineActions.actionFor(disabled, brand)
                                == SoulKeysModeLineActions.Action.NONE,
                "an explicit no-action override can disable a built-in component action");
        String restored = SoulKeysModeLineActions.withAction(disabled,
                brand, SoulKeysModeLineActions.Action.OPEN_HOME);
        check(restored.isEmpty()
                        && SoulKeysModeLineActions.actionFor(restored, brand)
                                == SoulKeysModeLineActions.Action.OPEN_HOME,
                "selecting the built-in action restores the canonical default");

        String malformed = "status=bad,status=open_home,unknown=open_home,"
                + "language=open_home,suggestions=switch_engine,engine=switch_engine,"
                + "mode=switch_engine,layout=switch_engine";
        check("status=open_home".equals(
                        SoulKeysModeLineActions.normalizeStorage(malformed))
                        && SoulKeysModeLineActions.actionFor(malformed, status)
                                == SoulKeysModeLineActions.Action.OPEN_HOME
                        && SoulKeysModeLineActions.actionFor(malformed,
                                SoulKeysModeLine.ComponentId.LANGUAGE)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor(malformed, engine)
                                == SoulKeysModeLineActions.Action.NONE
                        && SoulKeysModeLineActions.actionFor(malformed, layout)
                                == SoulKeysModeLineActions.Action.NONE,
                "storage normalization removes actions from the static engine and retired layout components");
        check(SoulKeysModeLineActions.Action.fromStorage("switch_engine")
                        == SoulKeysModeLineActions.Action.SWITCH_EDITOR_ENGINE
                        && SoulKeysModeLineActions.Action.fromStorage("toggle_layout")
                                == SoulKeysModeLineActions.Action.TOGGLE_LAYOUT
                        && SoulKeysModeLineActions.Action.fromStorage("not-an-action") == null,
                "action identifiers are stable and unknown values fail closed");

    }

    private static void testContextAndPrivacy() {
        String wordSeparators = " ,";
        String sentenceSeparators = ".!?";
        check("hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                        "hello ", wordSeparators, sentenceSeparators))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello, ", wordSeparators, sentenceSeparators))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello. ", wordSeparators, sentenceSeparators))
                        && "hello".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello!", wordSeparators, sentenceSeparators))
                        && "second".equals(SoulKeysModeLineSuggestionContext.previousWord(
                                "hello. second ", wordSeparators, sentenceSeparators))
                        && SoulKeysModeLineSuggestionContext.previousWord(
                                "!? ", wordSeparators, sentenceSeparators).isEmpty(),
                "previous-word extraction stays independent of sentence-boundary policy");
        check(SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                        "hello. ", sentenceSeparators)
                        && SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello! ", sentenceSeparators)
                        && SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello?! ", sentenceSeparators)
                        && !SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello, ", sentenceSeparators)
                        && !SoulKeysModeLineSuggestionContext.endsAtSentenceBoundary(
                                "hello. second ", sentenceSeparators),
                "sentence-ending contexts are rejected without corrupting previous-word extraction");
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
